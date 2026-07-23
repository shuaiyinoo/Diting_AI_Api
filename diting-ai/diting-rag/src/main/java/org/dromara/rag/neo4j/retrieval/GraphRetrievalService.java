package org.dromara.rag.neo4j.retrieval;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 图谱检索服务。
 * <p>
 * 核心检索引擎，实现图谱召回的完整流程：
 * 实体识别 → 实体匹配 → 图遍历 → 关联 Chunk 召回。
 * </p>
 *
 * @author Diting-RAG Team
 */
@Service
@Slf4j
public class GraphRetrievalService {

    private final Neo4jClient neo4jClient;
    private final QueryEntityExtractor entityExtractor;

    @Value("${graphrag.neo4j.max-depth:2}")
    private int maxDepth;

    @Value("${graphrag.neo4j.max-nodes:30}")
    private int maxNodes;

    @Value("${graphrag.neo4j.min-entity-score:0.5}")
    private double minEntityScore;

    public GraphRetrievalService(Neo4jClient neo4jClient,
                                  QueryEntityExtractor entityExtractor) {
        this.neo4jClient = neo4jClient;
        this.entityExtractor = entityExtractor;
    }

    /**
     * 图谱检索入口。
     * <p>
     * 流程：实体识别 → 实体匹配 → 图遍历 → 关联 Chunk 召回。
     * </p>
     *
     * @param groupId  群组 ID（限定检索范围）
     * @param question 用户问题
     * @return 图谱检索结果
     */
    public GraphRetrievalResult retrieve(Long groupId, String question) {
        long startMs = System.currentTimeMillis();

        // Step 1: 从问题中提取实体
        List<String> queryEntities = entityExtractor.extractEntities(question);
        log.debug("问题实体识别: groupId={}, entities={}", groupId, queryEntities);

        if (queryEntities.isEmpty()) {
            return GraphRetrievalResult.empty();
        }

        // Step 2: 在图谱中匹配实体（全文搜索 + groupId 过滤）
        List<GraphRetrievalResult.MatchedEntity> matchedEntities =
                matchEntities(groupId, queryEntities);

        if (matchedEntities.isEmpty()) {
            log.debug("图谱实体匹配为空: groupId={}", groupId);
            return GraphRetrievalResult.empty();
        }

        // Step 3: 多跳图遍历，发现关联实体和路径
        List<GraphRetrievalResult.GraphPath> paths =
                traverseGraph(groupId, matchedEntities, maxDepth);

        // Step 4: 通过 MENTIONS 关系反查关联 Chunk
        List<GraphHit> graphHits = findRelatedChunks(groupId, matchedEntities, paths);

        long durationMs = System.currentTimeMillis() - startMs;
        log.info("图谱检索完成: groupId={}, matchedEntities={}, paths={}, graphHits={}, elapsedMs={}",
                groupId, matchedEntities.size(), paths.size(), graphHits.size(), durationMs);

        return new GraphRetrievalResult(matchedEntities, paths, graphHits, durationMs);
    }

    /**
     * Step 2: 使用全文索引匹配实体。
     */
    private List<GraphRetrievalResult.MatchedEntity> matchEntities(Long groupId,
                                                                     List<String> queryEntities) {
        List<GraphRetrievalResult.MatchedEntity> results = new ArrayList<>();
        Set<String> seenNames = new LinkedHashSet<>();

        for (String entity : queryEntities) {
            // Lucene 查询语法特殊字符（?:~[] 等）会导致全文查询解析失败，先清洗
            String keyword = sanitizeFulltextKeyword(entity);
            if (keyword == null) {
                continue;
            }
            String cypher = """
                CALL db.index.fulltext.queryNodes('entity_name_index', $keyword)
                YIELD node, score
                WHERE score >= $minScore AND node.groupId = $groupId
                RETURN node.name AS name,
                       node.type AS type,
                       node.description AS description,
                       node.mentionCount AS mentionCount,
                       score
                ORDER BY score DESC
                LIMIT 5
                """;

            try {
                Collection<GraphRetrievalResult.MatchedEntity> matches = neo4jClient
                        .query(cypher)
                        .bind(keyword).to("keyword")
                        .bind(String.valueOf(groupId)).to("groupId")
                        .bind(minEntityScore).to("minScore")
                        .fetchAs(GraphRetrievalResult.MatchedEntity.class)
                        .mappedBy((typeSystem, record) ->
                                new GraphRetrievalResult.MatchedEntity(
                                        record.get("name").asString(),
                                        record.get("type").asString(),
                                        record.get("description").isNull() ? "" :
                                                record.get("description").asString(),
                                        record.get("mentionCount").asInt(),
                                        record.get("score").asDouble()
                                ))
                        .all();

                for (GraphRetrievalResult.MatchedEntity match : matches) {
                    if (seenNames.add(match.name())) {
                        results.add(match);
                    }
                }
            } catch (Exception e) {
                log.warn("实体匹配失败: entity={}, error={}", entity, e.getMessage());
            }
        }

        return results;
    }

    /**
     * Step 3: 多跳图遍历。
     * <p>
     * 从匹配的实体出发，遍历 1~N 跳的关系路径。
     * </p>
     */
    private List<GraphRetrievalResult.GraphPath> traverseGraph(Long groupId,
                                                                 List<GraphRetrievalResult.MatchedEntity> entities,
                                                                 int depth) {
        List<GraphRetrievalResult.GraphPath> allPaths = new ArrayList<>();

        for (GraphRetrievalResult.MatchedEntity entity : entities) {
            String cypher = String.format("""
                MATCH path = (start:Entity {name: $entityName, groupId: $groupId})
                      -[r*1..%d]->(end:Entity {groupId: $groupId})
                WHERE ALL(rel in r WHERE rel.confidence IS NULL OR rel.confidence > 0.5)
                WITH path, relationships(path) AS rels, nodes(path) AS ns
                UNWIND range(0, size(rels)-1) AS i
                RETURN
                    ns[i].name AS headName,
                    ns[i].type AS headType,
                    type(rels[i]) AS relation,
                    coalesce(rels[i].confidence, 0.8) AS confidence,
                    ns[i+1].name AS tailName,
                    ns[i+1].type AS tailType,
                    length(path) AS hopCount
                ORDER BY hopCount ASC, confidence DESC
                LIMIT $maxNodes
                """, depth);

            try {
                Collection<GraphRetrievalResult.GraphPath> paths = neo4jClient
                        .query(cypher)
                        .bind(entity.name()).to("entityName")
                        .bind(String.valueOf(groupId)).to("groupId")
                        .bind(maxNodes).to("maxNodes")
                        .fetchAs(GraphRetrievalResult.GraphPath.class)
                        .mappedBy((typeSystem, record) ->
                                new GraphRetrievalResult.GraphPath(
                                        record.get("headName").asString(),
                                        record.get("headType").asString(),
                                        record.get("relation").asString(),
                                        record.get("tailName").asString(),
                                        record.get("tailType").asString(),
                                        record.get("confidence").asDouble(),
                                        record.get("hopCount").asInt()
                                ))
                        .all();

                allPaths.addAll(paths);
            } catch (Exception e) {
                log.warn("图遍历失败: entity={}, error={}", entity.name(), e.getMessage());
            }
        }

        return allPaths;
    }

    /**
     * Step 4: 通过 MENTIONS 关系反查关联 Chunk。
     */
    private List<GraphHit> findRelatedChunks(Long groupId,
                                              List<GraphRetrievalResult.MatchedEntity> entities,
                                              List<GraphRetrievalResult.GraphPath> paths) {
        // 收集所有涉及的实体名
        Set<String> allEntityNames = new LinkedHashSet<>();
        entities.forEach(e -> allEntityNames.add(e.name()));
        paths.forEach(p -> {
            allEntityNames.add(p.headName());
            allEntityNames.add(p.tailName());
        });

        if (allEntityNames.isEmpty()) {
            return List.of();
        }

        String cypher = """
            UNWIND $entityNames AS entityName
            MATCH (e:Entity {name: entityName, groupId: $groupId})<-[:MENTIONS]-(c:Chunk)
            WHERE c.groupId = $groupId
            WITH c, collect(DISTINCT e.name) AS mentionedEntities,
                 count(DISTINCT e) AS entityCount
            RETURN
                c.id AS chunkId,
                c.text AS text,
                c.documentId AS documentId,
                c.chunkIndex AS chunkIndex,
                mentionedEntities,
                entityCount
            ORDER BY entityCount DESC
            LIMIT $limit
            """;

        try {
            return new ArrayList<>(neo4jClient
                    .query(cypher)
                    .bind(allEntityNames).to("entityNames")
                    .bind(String.valueOf(groupId)).to("groupId")
                    .bind(maxNodes).to("limit")
                    .fetchAs(GraphHit.class)
                    .mappedBy((typeSystem, record) ->
                            new GraphHit(
                                    record.get("documentId").isNull() ? null :
                                            Long.parseLong(record.get("documentId").asString()),
                                    record.get("chunkId").isNull() ? null :
                                            Long.parseLong(record.get("chunkId").asString()),
                                    record.get("chunkIndex").isNull() ? 0 :
                                            record.get("chunkIndex").asInt(),
                                    record.get("text").asString(),
                                    record.get("entityCount").asInt(),
                                    record.get("mentionedEntities").isNull() ? List.of() :
                                            new ArrayList<>(record.get("mentionedEntities").asList(org.neo4j.driver.Value::asString)),
                                    calculateChunkScore(record.get("entityCount").asInt(),
                                            record.get("chunkIndex").asInt())
                            ))
                    .all());
        } catch (Exception e) {
            log.warn("关联 Chunk 查询失败: {}", e.getMessage());
            return List.of();
        }
    }

    /**
     * 清洗全文检索关键词：仅保留 Unicode 字母、数字和空白，
     * 去除 Lucene 查询语法特殊字符，清洗后为空则返回 null。
     */
    private String sanitizeFulltextKeyword(String keyword) {
        if (keyword == null) {
            return null;
        }
        String cleaned = keyword
                .replaceAll("[^\\p{L}\\p{N} ]+", " ")
                .replaceAll("\\s+", " ")
                .trim();
        return cleaned.isEmpty() ? null : cleaned;
    }

    /**
     * 计算 Chunk 的图谱检索得分。
     * <p>
     * 基于命中实体数和切片位置综合评分。
     * </p>
     */
    private double calculateChunkScore(int entityCount, int chunkIndex) {
        double baseScore = Math.min(1.0, entityCount * 0.25);
        // 靠前的切片略有加分（通常包含更多概述性信息）
        double positionBonus = chunkIndex == 0 ? 0.1 : 0;
        return Math.min(1.0, baseScore + positionBonus);
    }
}
