package org.dromara.rag.neo4j.repository;

import org.dromara.rag.neo4j.entity.ChunkNode;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Chunk 节点 Repository —— 提供切片查询操作。
 *
 * @author Diting-RAG Team
 */
public interface ChunkNodeRepository extends Neo4jRepository<ChunkNode, String> {

    /**
     * 按 ID 查找 Chunk
     */
    Optional<ChunkNode> findById(String id);

    /**
     * 按群组 ID 查询所有 Chunk
     */
    List<ChunkNode> findByGroupId(String groupId);

    /**
     * 按文档 ID 查询所有 Chunk
     */
    List<ChunkNode> findByDocumentId(String documentId);

    /**
     * 查询提及指定实体的所有 Chunk
     */
    @Query("""
        MATCH (e:Entity {name: $entityName, groupId: $groupId})<-[:MENTIONS]-(c:Chunk)
        WHERE c.groupId = $groupId
        RETURN c
        ORDER BY c.chunkIndex ASC
        """)
    List<ChunkNode> findChunksMentioningEntity(@Param("entityName") String entityName,
                                                @Param("groupId") String groupId);

    /**
     * 查询提及多个实体的 Chunk（按实体命中数排序）
     */
    @Query("""
        UNWIND $entityNames AS entityName
        MATCH (e:Entity {name: entityName, groupId: $groupId})<-[:MENTIONS]-(c:Chunk)
        WHERE c.groupId = $groupId
        WITH c, count(DISTINCT e) AS entityCount
        WHERE entityCount >= $minEntityCount
        RETURN c, entityCount
        ORDER BY entityCount DESC
        LIMIT $limit
        """)
    List<ChunkNode> findChunksMentioningEntities(@Param("entityNames") List<String> entityNames,
                                                  @Param("groupId") String groupId,
                                                  @Param("minEntityCount") int minEntityCount,
                                                  @Param("limit") int limit);

    /**
     * 删除文档的所有 Chunk 和关联关系
     */
    @Query("""
        MATCH (d:Document {id: $docId})-[:HAS_CHUNK]->(c:Chunk)
        OPTIONAL MATCH (c)-[r]-()
        DELETE r, c
        """)
    void deleteChunksByDocumentId(@Param("docId") String docId);
}
