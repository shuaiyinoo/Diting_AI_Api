package org.dromara.rag.neo4j.retrieval;

import java.util.List;

/**
 * 图谱检索结果。
 * <p>
 * 封装图谱检索的完整结果，包括匹配的实体、关系路径和关联的 Chunk。
 * </p>
 *
 * @param matchedEntities 匹配的实体列表
 * @param paths           关系路径列表
 * @param graphHits       关联的 Chunk 列表
 * @param durationMs      检索耗时（毫秒）
 *
 * @author Diting-RAG Team
 */
public record GraphRetrievalResult(
        List<MatchedEntity> matchedEntities,
        List<GraphPath> paths,
        List<GraphHit> graphHits,
        long durationMs
) {
    /**
     * 创建空的图谱检索结果。
     */
    public static GraphRetrievalResult empty() {
        return new GraphRetrievalResult(List.of(), List.of(), List.of(), 0);
    }

    /**
     * 是否有有效的检索结果。
     */
    public boolean hasResults() {
        return graphHits != null && !graphHits.isEmpty();
    }

    /**
     * 匹配的实体。
     */
    public record MatchedEntity(
            String name,
            String type,
            String description,
            int mentionCount,
            double score
    ) {
    }

    /**
     * 关系路径。
     */
    public record GraphPath(
            String headName,
            String headType,
            String relation,
            String tailName,
            String tailType,
            double confidence,
            int hopCount
    ) {
    }
}
