package org.dromara.rag.engine.neo4j;

import lombok.extern.slf4j.Slf4j;
import org.dromara.rag.neo4j.retrieval.GraphHit;
import org.dromara.rag.neo4j.retrieval.GraphRetrievalResult;
import org.dromara.rag.neo4j.retrieval.GraphRetrievalService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Neo4j 图谱检索适配器。
 * <p>
 * 封装图谱检索服务，提供统一的检索接口供 HybridChunkRetrievalService 调用。
 * 仅在 graphrag.neo4j.enabled=true 时启用。
 * </p>
 *
 * @author Diting-RAG Team
 */
@Component
@Slf4j
@ConditionalOnProperty(name = "graphrag.neo4j.enabled", havingValue = "true")
public class Neo4jRetrievalAdapter {

    private final GraphRetrievalService graphRetrievalService;

    public Neo4jRetrievalAdapter(GraphRetrievalService graphRetrievalService) {
        this.graphRetrievalService = graphRetrievalService;
    }

    /**
     * 执行图谱检索，返回与问题相关的文档切片。
     *
     * @param groupId  群组 ID
     * @param question 用户问题
     * @param topK     返回的最大结果数
     * @return 图谱检索命中列表
     */
    public List<GraphHit> search(Long groupId, String question, int topK) {
        long startNano = System.nanoTime();
        try {
            GraphRetrievalResult result = graphRetrievalService.retrieve(groupId, question);
            List<GraphHit> hits = result.graphHits().stream()
                    .limit(topK)
                    .toList();
            long elapsedMs = (System.nanoTime() - startNano) / 1_000_000;
            log.info("图谱检索完成: groupId={}, topK={}, hitCount={}, elapsedMs={}",
                    groupId, topK, hits.size(), elapsedMs);
            return hits;
        } catch (Exception e) {
            long elapsedMs = (System.nanoTime() - startNano) / 1_000_000;
            log.warn("图谱检索失败，降级为空结果: groupId={}, elapsedMs={}, reason={}",
                    groupId, elapsedMs, e.getMessage());
            return List.of();
        }
    }
}
