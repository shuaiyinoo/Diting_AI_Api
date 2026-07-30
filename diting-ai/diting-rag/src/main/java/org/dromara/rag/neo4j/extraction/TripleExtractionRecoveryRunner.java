package org.dromara.rag.neo4j.extraction;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 启动时恢复未完成的三元组抽取任务。
 *
 * <p>当服务异常中断时，已处于 READY 状态的文档可能三元组抽取尚未完成
 * （从未触发、中途中断或部分 chunk 失败）。本组件在 Spring 启动完成后
 * 扫描所有这类文档，异步重新触发三元组抽取。
 *
 * <p>通过配置项 {@code graphrag.neo4j.extraction.enabled} 控制是否启用。
 * 使用 {@code @Order(20)} 确保在 {@link org.dromara.rag.document.service.StaleProcessingDocumentRecoveryRunner}
 * 之后执行，保证 PROCESSING 文档已被标记为 FAILED/READY 后再检查三元抽取状态。
 *
 * @author Diting-RAG Team
 */
@Component
@Slf4j
@Order(20)
public class TripleExtractionRecoveryRunner implements ApplicationRunner {

    private final TripleExtractionOrchestrator orchestrator;

    @Value("${graphrag.neo4j.extraction.enabled:false}")
    private boolean extractionEnabled;

    public TripleExtractionRecoveryRunner(TripleExtractionOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!extractionEnabled) {
            log.info("三元组抽取未启用，跳过启动恢复检查");
            return;
        }

        try {
            List<Long> documentIds = orchestrator.findDocumentsNeedingExtraction();
            if (documentIds == null || documentIds.isEmpty()) {
                log.info("启动检查三元抽取恢复完成，无需恢复");
                return;
            }

            log.warn("启动恢复三元组抽取: documentCount={}, documentIds={}",
                    documentIds.size(), documentIds);

            for (Long documentId : documentIds) {
                try {
                    log.info("开始恢复三元组抽取: documentId={}", documentId);
                    orchestrator.orchestrateByDocumentId(documentId);
                    log.info("恢复三元组抽取完成: documentId={}", documentId);
                } catch (Exception e) {
                    log.warn("恢复三元组抽取失败: documentId={}, reason={}", documentId, e.getMessage());
                }
            }

            log.info("启动恢复三元组抽取全部完成: processedCount={}", documentIds.size());
        } catch (Exception e) {
            log.error("启动恢复三元组抽取异常: {}", e.getMessage(), e);
        }
    }
}
