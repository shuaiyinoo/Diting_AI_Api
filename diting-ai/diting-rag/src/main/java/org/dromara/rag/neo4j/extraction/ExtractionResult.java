package org.dromara.rag.neo4j.extraction;

import java.util.List;

/**
 * 单个 Chunk 的三元组抽取结果。
 *
 * @param chunkId    来源 chunk ID（来自 PostgreSQL）
 * @param sourceDoc  来源文档名
 * @param chunkText   chunk 原文
 * @param triples    抽取的三元组列表
 * @param entities   所有提及的实体（去重）
 *
 * @author Diting-RAG Team
 */
public record ExtractionResult(
        Long chunkId,
        String sourceDoc,
        String chunkText,
        List<Triple> triples,
        List<String> entities
) {
    /**
     * 创建空的抽取结果。
     */
    public static ExtractionResult empty(Long chunkId, String sourceDoc, String chunkText) {
        return new ExtractionResult(chunkId, sourceDoc, chunkText, List.of(), List.of());
    }

    /**
     * 是否有有效的三元组。
     */
    public boolean hasTriples() {
        return triples != null && !triples.isEmpty();
    }

    /**
     * 是否有抽取到的实体。
     */
    public boolean hasEntities() {
        return entities != null && !entities.isEmpty();
    }
}
