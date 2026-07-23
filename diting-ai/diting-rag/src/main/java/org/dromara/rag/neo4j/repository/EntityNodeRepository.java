package org.dromara.rag.neo4j.repository;

import org.dromara.rag.neo4j.entity.EntityNode;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * 实体节点 Repository —— 提供实体查询操作。
 *
 * @author Diting-RAG Team
 */
public interface EntityNodeRepository extends Neo4jRepository<EntityNode, Long> {

    /**
     * 按名称和群组 ID 查找实体
     */
    Optional<EntityNode> findByNameAndGroupId(String name, String groupId);

    /**
     * 按名称、类型和群组 ID 查找实体
     */
    Optional<EntityNode> findByNameAndTypeAndGroupId(String name, String type, String groupId);

    /**
     * 全文搜索实体（基于全文索引）
     */
    @Query("""
        CALL db.index.fulltext.queryNodes('entity_name_index', $keyword)
        YIELD node, score
        WHERE score >= $minScore AND node.groupId = $groupId
        RETURN node
        ORDER BY score DESC
        LIMIT $limit
        """)
    List<EntityNode> searchByKeyword(@Param("keyword") String keyword,
                                      @Param("groupId") String groupId,
                                      @Param("minScore") double minScore,
                                      @Param("limit") int limit);

    /**
     * 按群组 ID 查询所有实体
     */
    List<EntityNode> findByGroupId(String groupId);

    /**
     * 查询实体的邻居（1跳关系）
     */
    @Query("""
        MATCH (e:Entity {name: $name, groupId: $groupId})-[r]-(neighbor:Entity)
        WHERE neighbor.groupId = $groupId
        RETURN neighbor, r
        LIMIT $limit
        """)
    List<EntityNode> findNeighbors(@Param("name") String name,
                                    @Param("groupId") String groupId,
                                    @Param("limit") int limit);

    /**
     * 统计群组内实体数量
     */
    long countByGroupId(String groupId);
}
