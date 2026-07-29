package org.dromara.rag.neo4j.model.vo;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * 图谱可视化数据 VO。
 * <p>
 * 字段命名对齐前端 topology-graph-vue 的 GraphJsonData 结构（nodes/lines），
 * 前端将 edges 映射为 lines（from/to）后即可直接渲染。
 * </p>
 *
 * @param nodes      节点列表
 * @param edges      边列表
 * @param durationMs 查询耗时（毫秒）
 *
 * @author Diting-RAG Team
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record GraphVisualizationVO(
        List<Node> nodes,
        List<Edge> edges,
        long durationMs
) {

    public static GraphVisualizationVO empty() {
        return new GraphVisualizationVO(List.of(), List.of(), 0);
    }

    /**
     * 图谱节点。
     *
     * @param id           节点唯一标识（实体名）
     * @param name         显示名称
     * @param type         实体类型（用于前端着色）
     * @param category     可视化分类：matched（命中实体）/ related（关联实体）
     * @param description  实体描述
     * @param mentionCount 被提及次数
     * @param score        相关性得分
     */
    public record Node(
            String id,
            String name,
            String type,
            String category,
            String description,
            int mentionCount,
            double score
    ) {
    }

    /**
     * 图谱边。
     *
     * @param source     起始节点 ID
     * @param target     目标节点 ID
     * @param relation   关系类型
     * @param confidence 置信度
     */
    public record Edge(
            String source,
            String target,
            String relation,
            double confidence
    ) {
    }
}
