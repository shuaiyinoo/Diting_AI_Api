package org.dromara.rag.neo4j.retrieval;

import java.util.List;

/**
 * 图谱检索命中结果。
 * <p>
 * 表示通过图谱检索找到的一个 Chunk 及其关联信息。
 * </p>
 *
 * @param documentId      文档 ID
 * @param chunkId         chunk ID
 * @param chunkIndex      切片序号
 * @param text            切片文本
 * @param entityCount     关联的实体数量
 * @param mentionedEntities 关联的实体名称列表
 * @param score           检索得分
 *
 * @author Diting-RAG Team
 */
public record GraphHit(
        Long documentId,
        Long chunkId,
        Integer chunkIndex,
        String text,
        int entityCount,
        List<String> mentionedEntities,
        double score
) {
}
