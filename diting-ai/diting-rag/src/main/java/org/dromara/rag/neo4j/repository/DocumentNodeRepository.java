package org.dromara.rag.neo4j.repository;

import org.dromara.rag.neo4j.entity.DocumentNode;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * 文档节点 Repository —— 提供文档查询操作。
 *
 * @author Diting-RAG Team
 */
public interface DocumentNodeRepository extends Neo4jRepository<DocumentNode, String> {

    /**
     * 按 ID 查找文档
     */
    Optional<DocumentNode> findById(String id);

    /**
     * 按群组 ID 查询所有文档
     */
    List<DocumentNode> findByGroupId(String groupId);

    /**
     * 按群组 ID 统计文档数量
     */
    long countByGroupId(String groupId);

    /**
     * 删除文档及其所有 Chunk 和关系
     */
    @Query("""
        MATCH (d:Document {id: $docId})
        OPTIONAL MATCH (d)-[:HAS_CHUNK]->(c:Chunk)
        OPTIONAL MATCH (c)-[r]-()
        DELETE d, r, c
        """)
    void deleteDocumentAndRelated(@Param("docId") String docId);
}
