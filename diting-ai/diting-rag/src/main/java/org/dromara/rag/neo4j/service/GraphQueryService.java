package org.dromara.rag.neo4j.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.dromara.rag.document.mapper.DocumentMapper;
import org.dromara.rag.document.model.entity.DocumentEntity;
import org.dromara.rag.neo4j.model.vo.EntityDetailVO;
import org.dromara.rag.neo4j.model.vo.EntityPageVO;
import org.dromara.rag.neo4j.model.vo.GraphStatisticsVO;
import org.dromara.rag.neo4j.model.vo.GraphVisualizationVO;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 图谱只读查询服务。
 * <p>
 * 为知识图谱前端模块提供数据支撑：全图采样、实体中心子图、实体分页检索、
 * 实体详情（关系 + 提及切片）、实体类型清单和图谱统计。
 * 所有查询均按 {@code groupId} 隔离。
 * </p>
 *
 * @author Diting-RAG Team
 */
@Service
@Slf4j
@ConditionalOnProperty(name = "graphrag.neo4j.enabled", havingValue = "true")
public class GraphQueryService {

    /** 全图采样默认节点上限 */
    private static final int OVERVIEW_MAX_LIMIT = 300;
    /** 子图默认返回边上限 */
    private static final int SUBGRAPH_EDGE_LIMIT = 120;
    /** 实体详情中提及切片上限 */
    private static final int MENTIONED_CHUNK_LIMIT = 10;
    /** 切片摘要最大长度 */
    private static final int SNIPPET_MAX_LENGTH = 180;

    private final Neo4jClient neo4jClient;
    private final DocumentMapper documentMapper;

    public GraphQueryService(Neo4jClient neo4jClient, DocumentMapper documentMapper) {
        this.neo4jClient = neo4jClient;
        this.documentMapper = documentMapper;
    }

    /**
     * 全图采样：按提及次数取 Top-N 实体及其内部关系，用于探索页首屏。
     */
    public GraphVisualizationVO overview(Long groupId, int limit) {
        long startMs = System.currentTimeMillis();
        int cappedLimit = Math.min(Math.max(limit, 1), OVERVIEW_MAX_LIMIT);
        String gid = String.valueOf(groupId);

        String nodeCypher = """
            MATCH (e:Entity {groupId: $groupId})
            RETURN e.name AS name, e.type AS type, e.description AS description,
                   coalesce(e.mentionCount, 0) AS mentionCount
            ORDER BY mentionCount DESC, name ASC
            LIMIT $limit
            """;
        List<GraphVisualizationVO.Node> nodes = new ArrayList<>(neo4jClient
                .query(nodeCypher)
                .bind(gid).to("groupId")
                .bind(cappedLimit).to("limit")
                .fetchAs(GraphVisualizationVO.Node.class)
                .mappedBy((typeSystem, record) -> new GraphVisualizationVO.Node(
                        record.get("name").asString(),
                        record.get("name").asString(),
                        record.get("type").isNull() ? "UNKNOWN" : record.get("type").asString(),
                        null,
                        record.get("description").isNull() ? "" : record.get("description").asString(),
                        record.get("mentionCount").asInt(),
                        0D))
                .all());

        List<GraphVisualizationVO.Edge> edges = nodes.isEmpty()
                ? List.of()
                : GraphVisualizationVO.deduplicateEdges(
                        queryEdgesAmong(gid, nodes.stream().map(GraphVisualizationVO.Node::id).toList(), cappedLimit * 2));

        return new GraphVisualizationVO(nodes, edges, System.currentTimeMillis() - startMs);
    }

    /**
     * 实体中心子图：以指定实体为中心，返回 1~depth 跳的无向邻域（探索页节点扩展 / 证据溯源）。
     */
    public GraphVisualizationVO subgraph(Long groupId, String entityName, int depth) {
        long startMs = System.currentTimeMillis();
        int cappedDepth = Math.min(Math.max(depth, 1), 3);
        String gid = String.valueOf(groupId);

        String cypher = String.format("""
            MATCH (start:Entity {name: $entityName, groupId: $groupId})
            MATCH path = (start)-[r*1..%d]-(other:Entity {groupId: $groupId})
            WITH relationships(path) AS rels, nodes(path) AS ns
            UNWIND range(0, size(rels)-1) AS i
            RETURN DISTINCT
                ns[i].name AS headName,
                ns[i].type AS headType,
                ns[i].description AS headDescription,
                coalesce(ns[i].mentionCount, 0) AS headMentionCount,
                type(rels[i]) AS relation,
                coalesce(rels[i].confidence, 0.8) AS confidence,
                ns[i+1].name AS tailName,
                ns[i+1].type AS tailType,
                ns[i+1].description AS tailDescription,
                coalesce(ns[i+1].mentionCount, 0) AS tailMentionCount
            LIMIT $limit
            """, cappedDepth);

        Map<String, GraphVisualizationVO.Node> nodeMap = new LinkedHashMap<>();
        List<GraphVisualizationVO.Edge> edges = new ArrayList<>();
        try {
            neo4jClient.query(cypher)
                    .bind(gid).to("groupId")
                    .bind(entityName).to("entityName")
                    .bind(SUBGRAPH_EDGE_LIMIT).to("limit")
                    .fetch()
                    .all()
                    .forEach(row -> {
                        putSubgraphNode(nodeMap, row, "head", entityName);
                        putSubgraphNode(nodeMap, row, "tail", entityName);
                        edges.add(new GraphVisualizationVO.Edge(
                                String.valueOf(row.get("headName")),
                                String.valueOf(row.get("tailName")),
                                String.valueOf(row.get("relation")),
                                row.get("confidence") instanceof Number n ? n.doubleValue() : 0.8D));
                    });
        } catch (Exception e) {
            log.warn("实体子图查询失败: groupId={}, entity={}, error={}", groupId, entityName, e.getMessage());
        }

        // 中心实体可能没有任何关系，确保其至少作为孤立节点返回
        if (nodeMap.values().stream().noneMatch(n -> entityName.equals(n.id()))) {
            fetchEntity(groupId, entityName).forEach(item -> nodeMap.put(item.name(),
                    new GraphVisualizationVO.Node(item.name(), item.name(), item.type(),
                            "matched", item.description(), item.mentionCount(), 1D)));
        }

        return new GraphVisualizationVO(
                List.copyOf(nodeMap.values()),
                GraphVisualizationVO.deduplicateEdges(edges),
                System.currentTimeMillis() - startMs);
    }

    /**
     * 实体分页检索。
     */
    public EntityPageVO entities(Long groupId, String keyword, String type, int page, int pageSize) {
        String gid = String.valueOf(groupId);
        int safePage = Math.max(page, 1);
        int safePageSize = Math.min(Math.max(pageSize, 1), 100);

        StringBuilder where = new StringBuilder("WHERE true ");
        if (StringUtils.hasText(keyword)) {
            where.append("AND (e.name CONTAINS $keyword OR coalesce(e.description, '') CONTAINS $keyword) ");
        }
        if (StringUtils.hasText(type)) {
            where.append("AND e.type = $type ");
        }

        String countCypher = "MATCH (e:Entity {groupId: $groupId}) " + where + "RETURN count(e) AS total";
        String listCypher = "MATCH (e:Entity {groupId: $groupId}) " + where + """
            RETURN e.name AS name, e.type AS type, e.description AS description,
                   coalesce(e.mentionCount, 0) AS mentionCount
            ORDER BY mentionCount DESC, name ASC
            SKIP $skip LIMIT $pageSize
            """;

        var countQuery = neo4jClient.query(countCypher).bind(gid).to("groupId");
        var listQuery = neo4jClient.query(listCypher).bind(gid).to("groupId");
        if (StringUtils.hasText(keyword)) {
            countQuery = countQuery.bind(keyword.trim()).to("keyword");
            listQuery = listQuery.bind(keyword.trim()).to("keyword");
        }
        if (StringUtils.hasText(type)) {
            countQuery = countQuery.bind(type).to("type");
            listQuery = listQuery.bind(type).to("type");
        }

        long total = countQuery.fetchAs(Long.class)
                .mappedBy((typeSystem, record) -> record.get("total").asLong())
                .one()
                .orElse(0L);

        List<EntityPageVO.Item> items = new ArrayList<>(listQuery
                .bind((long) (safePage - 1) * safePageSize).to("skip")
                .bind((long) safePageSize).to("pageSize")
                .fetchAs(EntityPageVO.Item.class)
                .mappedBy((typeSystem, record) -> new EntityPageVO.Item(
                        record.get("name").asString(),
                        record.get("type").isNull() ? "UNKNOWN" : record.get("type").asString(),
                        record.get("description").isNull() ? "" : record.get("description").asString(),
                        record.get("mentionCount").asInt()))
                .all());

        return new EntityPageVO(items, total, safePage, safePageSize);
    }

    /**
     * 实体详情：基础属性 + 关联关系 + 提及切片（文件名从关系库补充）。
     */
    public EntityDetailVO entityDetail(Long groupId, String name) {
        String gid = String.valueOf(groupId);

        EntityPageVO.Item base = fetchEntity(groupId, name).stream().findFirst().orElse(null);
        if (base == null) {
            return null;
        }

        String relationCypher = """
            MATCH (e:Entity {name: $name, groupId: $groupId})-[r]-(o:Entity {groupId: $groupId})
            RETURN type(r) AS relation,
                   CASE WHEN startNode(r) = e THEN 'OUTGOING' ELSE 'INCOMING' END AS direction,
                   o.name AS peerName,
                   coalesce(o.type, 'UNKNOWN') AS peerType,
                   coalesce(r.confidence, 0.8) AS confidence
            ORDER BY confidence DESC
            LIMIT 50
            """;
        List<EntityDetailVO.RelationItem> relations = new ArrayList<>(neo4jClient
                .query(relationCypher)
                .bind(gid).to("groupId")
                .bind(name).to("name")
                .fetchAs(EntityDetailVO.RelationItem.class)
                .mappedBy((typeSystem, record) -> new EntityDetailVO.RelationItem(
                        record.get("direction").asString(),
                        record.get("relation").asString(),
                        record.get("peerName").asString(),
                        record.get("peerType").asString(),
                        record.get("confidence").asDouble()))
                .all());

        String mentionCypher = """
            MATCH (e:Entity {name: $name, groupId: $groupId})<-[:MENTIONS]-(c:Chunk {groupId: $groupId})
            RETURN c.documentId AS documentId, c.id AS chunkId,
                   coalesce(c.chunkIndex, 0) AS chunkIndex, c.text AS text
            ORDER BY c.documentId ASC, chunkIndex ASC
            LIMIT $limit
            """;
        List<EntityDetailVO.MentionedChunk> mentionedChunks = new ArrayList<>(neo4jClient
                .query(mentionCypher)
                .bind(gid).to("groupId")
                .bind(name).to("name")
                .bind(MENTIONED_CHUNK_LIMIT).to("limit")
                .fetchAs(EntityDetailVO.MentionedChunk.class)
                .mappedBy((typeSystem, record) -> new EntityDetailVO.MentionedChunk(
                        record.get("documentId").isNull() ? null
                                : Long.parseLong(record.get("documentId").asString()),
                        null,
                        record.get("chunkId").isNull() ? null
                                : Long.parseLong(record.get("chunkId").asString()),
                        record.get("chunkIndex").asInt(),
                        summarize(record.get("text").isNull() ? "" : record.get("text").asString())))
                .all());

        fillFileNames(mentionedChunks);

        return new EntityDetailVO(
                base.name(), base.type(), base.description(), base.mentionCount(),
                relations, mentionedChunks);
    }

    /**
     * 实体类型清单（前端筛选器）。
     */
    public List<String> types(Long groupId) {
        String cypher = """
            MATCH (e:Entity {groupId: $groupId})
            WHERE e.type IS NOT NULL
            RETURN DISTINCT e.type AS type
            ORDER BY type ASC
            """;
        return new ArrayList<>(neo4jClient
                .query(cypher)
                .bind(String.valueOf(groupId)).to("groupId")
                .fetchAs(String.class)
                .mappedBy((typeSystem, record) -> record.get("type").asString())
                .all());
    }

    /**
     * 图谱统计。
     */
    public GraphStatisticsVO statistics(Long groupId) {
        String gid = String.valueOf(groupId);

        long entityCount = countSingle("MATCH (e:Entity {groupId: $groupId}) RETURN count(e) AS c", gid);
        long relationCount = countSingle(
                "MATCH (:Entity {groupId: $groupId})-[r]->(:Entity {groupId: $groupId}) RETURN count(r) AS c", gid);
        long chunkCount = countSingle("MATCH (c:Chunk {groupId: $groupId}) RETURN count(c) AS c", gid);

        String entityTypeCypher = """
            MATCH (e:Entity {groupId: $groupId})
            RETURN coalesce(e.type, 'UNKNOWN') AS type, count(*) AS count
            ORDER BY count DESC
            """;
        List<GraphStatisticsVO.TypeCount> entityTypes = queryTypeCounts(entityTypeCypher, gid);

        String relationTypeCypher = """
            MATCH (:Entity {groupId: $groupId})-[r]->(:Entity {groupId: $groupId})
            RETURN type(r) AS type, count(*) AS count
            ORDER BY count DESC
            LIMIT 15
            """;
        List<GraphStatisticsVO.TypeCount> relationTypes = queryTypeCounts(relationTypeCypher, gid);

        String topEntityCypher = """
            MATCH (e:Entity {groupId: $groupId})
            RETURN e.name AS name, coalesce(e.type, 'UNKNOWN') AS type,
                   coalesce(e.mentionCount, 0) AS mentionCount
            ORDER BY mentionCount DESC
            LIMIT 10
            """;
        List<GraphStatisticsVO.TopEntity> topEntities = new ArrayList<>(neo4jClient
                .query(topEntityCypher)
                .bind(gid).to("groupId")
                .fetchAs(GraphStatisticsVO.TopEntity.class)
                .mappedBy((typeSystem, record) -> new GraphStatisticsVO.TopEntity(
                        record.get("name").asString(),
                        record.get("type").asString(),
                        record.get("mentionCount").asInt()))
                .all());

        return new GraphStatisticsVO(
                entityCount, relationCount, chunkCount,
                entityTypes, relationTypes, topEntities);
    }

    // ==================== 私有辅助方法 ====================

    /** 查询指定实体名集合内部的关系边 */
    private List<GraphVisualizationVO.Edge> queryEdgesAmong(String gid, List<String> names, int limit) {
        String cypher = """
            MATCH (a:Entity {groupId: $groupId})-[r]->(b:Entity {groupId: $groupId})
            WHERE a.name IN $names AND b.name IN $names
            RETURN a.name AS source, b.name AS target,
                   type(r) AS relation, coalesce(r.confidence, 0.8) AS confidence
            LIMIT $limit
            """;
        try {
            return new ArrayList<>(neo4jClient
                    .query(cypher)
                    .bind(gid).to("groupId")
                    .bind(names).to("names")
                    .bind(limit).to("limit")
                    .fetchAs(GraphVisualizationVO.Edge.class)
                    .mappedBy((typeSystem, record) -> new GraphVisualizationVO.Edge(
                            record.get("source").asString(),
                            record.get("target").asString(),
                            record.get("relation").asString(),
                            record.get("confidence").asDouble()))
                    .all());
        } catch (Exception e) {
            log.warn("全图采样关系查询失败: error={}", e.getMessage());
            return List.of();
        }
    }

    /** 将子图查询行中的头/尾节点放入节点集合（中心实体标记为 matched） */
    private void putSubgraphNode(Map<String, GraphVisualizationVO.Node> nodeMap,
                                 Map<String, Object> row, String prefix, String centerName) {
        String name = String.valueOf(row.get(prefix + "Name"));
        nodeMap.computeIfAbsent(name, key -> {
            Object type = row.get(prefix + "Type");
            Object description = row.get(prefix + "Description");
            Object mentionCount = row.get(prefix + "MentionCount");
            return new GraphVisualizationVO.Node(
                    key,
                    key,
                    type == null ? "UNKNOWN" : String.valueOf(type),
                    key.equals(centerName) ? "matched" : "related",
                    description == null ? "" : String.valueOf(description),
                    mentionCount instanceof Number n ? n.intValue() : 0,
                    key.equals(centerName) ? 1D : 0D);
        });
    }

    /** 查询单个实体基础信息 */
    private List<EntityPageVO.Item> fetchEntity(Long groupId, String name) {
        String cypher = """
            MATCH (e:Entity {name: $name, groupId: $groupId})
            RETURN e.name AS name, e.type AS type, e.description AS description,
                   coalesce(e.mentionCount, 0) AS mentionCount
            LIMIT 1
            """;
        return new ArrayList<>(neo4jClient
                .query(cypher)
                .bind(String.valueOf(groupId)).to("groupId")
                .bind(name).to("name")
                .fetchAs(EntityPageVO.Item.class)
                .mappedBy((typeSystem, record) -> new EntityPageVO.Item(
                        record.get("name").asString(),
                        record.get("type").isNull() ? "UNKNOWN" : record.get("type").asString(),
                        record.get("description").isNull() ? "" : record.get("description").asString(),
                        record.get("mentionCount").asInt()))
                .all());
    }

    /** 从关系库批量补充切片所属文档的文件名 */
    private void fillFileNames(List<EntityDetailVO.MentionedChunk> mentionedChunks) {
        Set<Long> documentIds = new LinkedHashSet<>();
        for (EntityDetailVO.MentionedChunk chunk : mentionedChunks) {
            if (chunk.documentId() != null) {
                documentIds.add(chunk.documentId());
            }
        }
        if (documentIds.isEmpty()) {
            return;
        }
        try {
            List<DocumentEntity> documents = documentMapper.selectList(
                    new LambdaQueryWrapper<DocumentEntity>()
                            .select(DocumentEntity::getId, DocumentEntity::getFileName)
                            .in(DocumentEntity::getId, documentIds));
            Map<Long, String> fileNameById = new LinkedHashMap<>();
            for (DocumentEntity document : documents) {
                fileNameById.put(document.getId(), document.getFileName());
            }
            for (int i = 0; i < mentionedChunks.size(); i++) {
                EntityDetailVO.MentionedChunk chunk = mentionedChunks.get(i);
                String fileName = chunk.documentId() == null ? null : fileNameById.get(chunk.documentId());
                mentionedChunks.set(i, new EntityDetailVO.MentionedChunk(
                        chunk.documentId(), fileName, chunk.chunkId(), chunk.chunkIndex(), chunk.snippet()));
            }
        } catch (Exception e) {
            log.warn("补充文档文件名失败: error={}", e.getMessage());
        }
    }

    /** 执行单值计数查询 */
    private long countSingle(String cypher, String gid) {
        try {
            return neo4jClient.query(cypher)
                    .bind(gid).to("groupId")
                    .fetchAs(Long.class)
                    .mappedBy((typeSystem, record) -> record.get("c").asLong())
                    .one()
                    .orElse(0L);
        } catch (Exception e) {
            log.warn("图谱计数查询失败: error={}", e.getMessage());
            return 0L;
        }
    }

    /** 执行类型分布查询 */
    private List<GraphStatisticsVO.TypeCount> queryTypeCounts(String cypher, String gid) {
        try {
            return new ArrayList<>(neo4jClient
                    .query(cypher)
                    .bind(gid).to("groupId")
                    .fetchAs(GraphStatisticsVO.TypeCount.class)
                    .mappedBy((typeSystem, record) -> new GraphStatisticsVO.TypeCount(
                            record.get("type").asString(),
                            record.get("count").asLong()))
                    .all());
        } catch (Exception e) {
            log.warn("类型分布查询失败: error={}", e.getMessage());
            return List.of();
        }
    }

    /** 生成切片摘要 */
    private String summarize(String text) {
        if (!StringUtils.hasText(text)) {
            return null;
        }
        String normalized = text.replaceAll("\\s+", " ").trim();
        if (normalized.length() <= SNIPPET_MAX_LENGTH) {
            return normalized;
        }
        return normalized.substring(0, SNIPPET_MAX_LENGTH) + "...";
    }
}
