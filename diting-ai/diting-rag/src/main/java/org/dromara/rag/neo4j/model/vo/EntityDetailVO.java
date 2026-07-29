package org.dromara.rag.neo4j.model.vo;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * 图谱实体详情 VO。
 *
 * @param name            实体名
 * @param type            实体类型
 * @param description     实体描述
 * @param mentionCount    被提及次数
 * @param relations       关联关系列表（出向+入向）
 * @param mentionedChunks 提及该实体的文档切片
 *
 * @author Diting-RAG Team
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record EntityDetailVO(
        String name,
        String type,
        String description,
        int mentionCount,
        List<RelationItem> relations,
        List<MentionedChunk> mentionedChunks
) {

    /**
     * 关联关系项。
     *
     * @param direction  方向：OUTGOING（当前实体指向对方）/ INCOMING（对方指向当前实体）
     * @param relation   关系类型
     * @param peerName   对端实体名
     * @param peerType   对端实体类型
     * @param confidence 置信度
     */
    public record RelationItem(
            String direction,
            String relation,
            String peerName,
            String peerType,
            double confidence
    ) {
    }

    /**
     * 提及切片项。
     *
     * @param documentId 文档 ID
     * @param fileName   文件名（关系库补充，可能为空）
     * @param chunkId    切片 ID
     * @param chunkIndex 切片序号
     * @param snippet    切片摘要
     */
    public record MentionedChunk(
            Long documentId,
            String fileName,
            Long chunkId,
            Integer chunkIndex,
            String snippet
    ) {
    }
}
