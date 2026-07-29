package org.dromara.rag.neo4j.model.vo;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * 图谱统计数据 VO。
 *
 * @param entityCount   实体总数
 * @param relationCount 关系总数
 * @param chunkCount    切片总数
 * @param entityTypes   实体类型分布
 * @param relationTypes 关系类型分布
 * @param topEntities   提及次数 Top 实体
 *
 * @author Diting-RAG Team
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record GraphStatisticsVO(
        long entityCount,
        long relationCount,
        long chunkCount,
        List<TypeCount> entityTypes,
        List<TypeCount> relationTypes,
        List<TopEntity> topEntities
) {

    /**
     * 类型计数项。
     *
     * @param type  类型名
     * @param count 数量
     */
    public record TypeCount(
            String type,
            long count
    ) {
    }

    /**
     * Top 实体项。
     *
     * @param name         实体名
     * @param type         实体类型
     * @param mentionCount 被提及次数
     */
    public record TopEntity(
            String name,
            String type,
            int mentionCount
    ) {
    }
}
