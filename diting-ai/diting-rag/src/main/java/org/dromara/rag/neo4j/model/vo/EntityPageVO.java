package org.dromara.rag.neo4j.model.vo;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * 图谱实体分页结果 VO。
 *
 * @param items    当前页实体列表
 * @param total    符合条件的实体总数
 * @param page     当前页码（从 1 开始）
 * @param pageSize 每页大小
 *
 * @author Diting-RAG Team
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record EntityPageVO(
        List<Item> items,
        long total,
        int page,
        int pageSize
) {

    /**
     * 实体列表项。
     *
     * @param name         实体名
     * @param type         实体类型
     * @param description  实体描述
     * @param mentionCount 被提及次数
     */
    public record Item(
            String name,
            String type,
            String description,
            int mentionCount
    ) {
    }
}
