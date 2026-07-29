package org.dromara.rag.neo4j.model.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.dromara.rag.qa.model.vo.AskQuestionResponse;

import java.util.List;

/**
 * 图谱问答响应 VO。
 *
 * @param answered   是否成功回答（图谱中未检索到相关内容时为 false）
 * @param answer     回答内容
 * @param citations  引用来源（来自图谱检索命中的文档切片）
 * @param graph      本次问答涉及的图谱可视化数据（实体 + 关系）
 * @param durationMs 总耗时（毫秒）
 *
 * @author Diting-RAG Team
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record GraphChatVO(
        boolean answered,
        String answer,
        List<AskQuestionResponse.Citation> citations,
        GraphVisualizationVO graph,
        long durationMs
) {

    /**
     * 创建未命中的响应。
     */
    public static GraphChatVO unanswered(String message) {
        return new GraphChatVO(false, message, List.of(), GraphVisualizationVO.empty(), 0);
    }
}
