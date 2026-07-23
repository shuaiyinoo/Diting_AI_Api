package org.dromara.rag.neo4j.graph;

import lombok.extern.slf4j.Slf4j;
import org.dromara.rag.neo4j.extraction.ExtractionResult;
import org.dromara.rag.neo4j.extraction.Triple;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 图谱写入服务。
 * <p>
 * 负责将文档节点、Chunk 节点、实体节点和关系写入 Neo4j 图数据库。
 * 使用 MERGE 保证幂等性（重复写入不会创建重复节点）。
 * </p>
 *
 * @author Diting-RAG Team
 */
@Service
@Slf4j
public class GraphWriteService {

    private final Neo4jClient neo4jClient;

    public GraphWriteService(Neo4jClient neo4jClient) {
        this.neo4jClient = neo4jClient;
    }

    /**
     * 写入文档节点。
     *
     * @param docId    文档 ID
     * @param title    文档标题
     * @param groupId  群组 ID
     */
    public void saveDocument(String docId, String title, String groupId) {
        String cypher = """
            MERGE (d:Document {id: $docId})
            SET d.title = $title,
                d.groupId = $groupId,
                d.createdAt = datetime()
            """;

        neo4jClient.query(cypher)
                .bind(docId).to("docId")
                .bind(title).to("title")
                .bind(groupId).to("groupId")
                .run();

        log.debug("文档节点写入完成: docId={}, title={}", docId, title);
    }

    /**
     * 写入 Chunk 节点并关联到 Document。
     *
     * @param chunkId     chunk ID
     * @param text        切片文本
     * @param chunkIndex  切片序号
     * @param documentId  文档 ID
     * @param groupId     群组 ID
     */
    public void saveChunk(Long chunkId, String text, int chunkIndex,
                           Long documentId, Long groupId) {
        // 截断过长文本（Neo4j 存储限制）
        String truncatedText = text != null && text.length() > 10000
                ? text.substring(0, 10000) : text;

        String cypher = """
            MATCH (d:Document {id: $docId})
            MERGE (c:Chunk {id: $chunkId})
            SET c.text = $text,
                c.chunkIndex = $chunkIndex,
                c.groupId = $groupId,
                c.documentId = $docId
            MERGE (d)-[:HAS_CHUNK]->(c)
            """;

        neo4jClient.query(cypher)
                .bind(String.valueOf(chunkId)).to("chunkId")
                .bind(truncatedText).to("text")
                .bind(chunkIndex).to("chunkIndex")
                .bind(String.valueOf(documentId)).to("docId")
                .bind(String.valueOf(groupId)).to("groupId")
                .run();
    }

    /**
     * 批量写入三元组（实体和关系）。
     * <p>
     * 使用 APOC 的 apoc.merge.relationship 创建动态类型关系。
     * </p>
     *
     * @param results  抽取结果列表
     * @param groupId  群组 ID
     */
    public void saveTriples(List<ExtractionResult> results, Long groupId) {
        if (results == null || results.isEmpty()) {
            return;
        }

        int tripleCount = 0;
        int entityCount = 0;
        String groupIdStr = String.valueOf(groupId);

        for (ExtractionResult result : results) {
            String chunkId = result.chunkId() != null ? String.valueOf(result.chunkId()) : "unknown";

            // 记录三元组两端的实体名，避免重复创建独立实体节点
            Set<String> tripleEntityNames = new HashSet<>();
            if (result.triples() != null) {
                for (Triple triple : result.triples()) {
                    try {
                        saveSingleTriple(triple, chunkId, result.sourceDoc(), groupIdStr);
                        tripleCount++;
                        tripleEntityNames.add(triple.head());
                        tripleEntityNames.add(triple.tail());
                    } catch (Exception e) {
                        log.warn("写入三元组失败: ({})-[{}]->({}): {}",
                                triple.head(), triple.relation(), triple.tail(), e.getMessage());
                    }
                }
            }

            // 建立 Chunk -> Entity 的 MENTIONS 关系
            if (result.entities() != null) {
                for (String entityName : result.entities()) {
                    try {
                        // 未出现在任何三元组中的实体也要 MERGE 节点，否则 MENTIONS 会静默失败
                        if (!tripleEntityNames.contains(entityName)) {
                            mergeStandaloneEntity(entityName, groupIdStr);
                        }
                        linkChunkToEntity(chunkId, entityName, groupIdStr);
                    } catch (Exception e) {
                        log.warn("建立 MENTIONS 关系失败: chunkId={}, entity={}", chunkId, entityName);
                    }
                }
                entityCount += result.entities().size();
            }
        }

        log.info("图谱三元组写入完成: groupId={}, chunks={}, triples={}, entities={}",
                groupId, results.size(), tripleCount, entityCount);
    }

    /**
     * MERGE 独立实体节点（未出现在任何三元组中的实体）。
     * <p>
     * 仅按 (name, groupId) 匹配，兼容由三元组创建的带 type 的节点。
     * </p>
     */
    private void mergeStandaloneEntity(String entityName, String groupId) {
        String cypher = """
            MERGE (e:Entity {name: $entityName, groupId: $groupId})
            ON CREATE SET e.mentionCount = 1, e.createdAt = datetime()
            ON MATCH SET e.mentionCount = e.mentionCount + 1
            """;

        neo4jClient.query(cypher)
                .bind(entityName).to("entityName")
                .bind(groupId).to("groupId")
                .run();
    }

    /**
     * 写入单个三元组。
     * <p>
     * 关系类型是动态的（如 DEVELOPED_BY, CREATED_BY 等），
     * 使用 APOC 的 apoc.merge.relationship 过程。
     * </p>
     */
    private void saveSingleTriple(Triple triple, String chunkId, String sourceDoc, String groupId) {
        // 将关系类型转为大写下划线格式
        String relationType = Triple.normalizeRelationType(triple.relation());

        String cypher = """
            // MERGE 主体实体（存在则更新 mentionCount）
            MERGE (head:Entity {name: $headName, type: $headType, groupId: $groupId})
            ON CREATE SET head.mentionCount = 1, head.createdAt = datetime()
            ON MATCH SET head.mentionCount = head.mentionCount + 1

            // MERGE 客体实体
            MERGE (tail:Entity {name: $tailName, type: $tailType, groupId: $groupId})
            ON CREATE SET tail.mentionCount = 1, tail.createdAt = datetime()
            ON MATCH SET tail.mentionCount = tail.mentionCount + 1

            // 创建关系（带属性）
            WITH head, tail
            CALL apoc.merge.relationship(
                head,
                $relationType,
                {
                    confidence: $confidence,
                    sourceChunk: $chunkId,
                    sourceDoc: $sourceDoc,
                    createdAt: datetime()
                },
                {},
                tail,
                {}
            ) YIELD rel

            RETURN head, rel, tail
            """;

        neo4jClient.query(cypher)
                .bind(triple.head()).to("headName")
                .bind(triple.headType()).to("headType")
                .bind(triple.tail()).to("tailName")
                .bind(triple.tailType()).to("tailType")
                .bind(relationType).to("relationType")
                .bind(triple.confidence()).to("confidence")
                .bind(chunkId).to("chunkId")
                .bind(sourceDoc).to("sourceDoc")
                .bind(groupId).to("groupId")
                .run();
    }

    /**
     * 建立 Chunk -> Entity 的 MENTIONS 关系。
     * <p>
     * 必须带 groupId 过滤，避免跨群组同名实体被错误关联（多租户隔离）。
     * </p>
     */
    private void linkChunkToEntity(String chunkId, String entityName, String groupId) {
        String cypher = """
            MATCH (c:Chunk {id: $chunkId})
            MATCH (e:Entity {name: $entityName, groupId: $groupId})
            MERGE (c)-[:MENTIONS]->(e)
            """;

        neo4jClient.query(cypher)
                .bind(chunkId).to("chunkId")
                .bind(entityName).to("entityName")
                .bind(groupId).to("groupId")
                .run();
    }

    /**
     * 删除文档及其所有关联的 Chunk 和关系。
     *
     * @param docId   文档 ID
     * @param groupId 群组 ID
     */
    public void deleteDocumentAndRelated(String docId, String groupId) {
        String cypher = """
            MATCH (d:Document {id: $docId, groupId: $groupId})
            OPTIONAL MATCH (d)-[:HAS_CHUNK]->(c:Chunk)
            OPTIONAL MATCH (c)-[r]-()
            DELETE d, r, c
            """;

        neo4jClient.query(cypher)
                .bind(docId).to("docId")
                .bind(groupId).to("groupId")
                .run();

        // 清理不再被任何 Chunk 提及、且与其他实体无任何关系的孤儿实体
        String orphanCypher = """
            MATCH (e:Entity {groupId: $groupId})
            WHERE NOT (e)--()
            DELETE e
            """;

        neo4jClient.query(orphanCypher)
                .bind(groupId).to("groupId")
                .run();

        log.info("文档图谱数据删除完成: docId={}, groupId={}", docId, groupId);
    }
}
