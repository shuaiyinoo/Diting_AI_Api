package org.dromara.rag.neo4j.extraction;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.dromara.rag.enums.TripleExtractionStatus;
import org.dromara.rag.ingestion.mapper.DocumentChunkMapper;
import org.dromara.rag.ingestion.model.entity.DocumentChunkEntity;
import org.dromara.rag.neo4j.graph.GraphWriteService;
import org.dromara.rag.document.mapper.DocumentMapper;
import org.dromara.rag.document.model.entity.DocumentEntity;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 三元组抽取编排服务。
 * <p>
 * 负责逐 chunk 调用 LLM 抽取三元组，将每次抽取结果持久化到
 * {@code rag_triple_extraction_tasks} 子表，并在所有 chunk 抽取完成后
 * 触发后续图谱写入操作（实体合并 → Neo4j 持久化）。
 * </p>
 *
 * @author Diting-RAG Team
 */
@Service
@Slf4j
public class TripleExtractionOrchestrator {

    private final TripleExtractionTaskMapper taskMapper;
    private final TripleExtractionService extractionService;
    private final GraphWriteService graphWriteService;
    private final EntityMerger entityMerger;
    private final ObjectMapper objectMapper;
    private final DocumentChunkMapper documentChunkMapper;
    private final DocumentMapper documentMapper;

    /** 是否启用知识图谱抽取 */
    @Value("${graphrag.neo4j.extraction.enabled:false}")
    private boolean extractionEnabled;

    public TripleExtractionOrchestrator(
            TripleExtractionTaskMapper taskMapper,
            TripleExtractionService extractionService,
            ObjectProvider<GraphWriteService> graphWriteServiceProvider,
            ObjectProvider<EntityMerger> entityMergerProvider,
            DocumentChunkMapper documentChunkMapper,
            DocumentMapper documentMapper
    ) {
        this.taskMapper = taskMapper;
        this.extractionService = extractionService;
        this.graphWriteService = graphWriteServiceProvider.getIfAvailable();
        this.entityMerger = entityMergerProvider.getIfAvailable();
        this.objectMapper = new ObjectMapper();
        this.documentChunkMapper = documentChunkMapper;
        this.documentMapper = documentMapper;
    }

    /**
     * 执行文档的三元组抽取编排流程。
     * <p>
     * 流程：
     * <ol>
     *   <li>清理该文档之前的抽取记录</li>
     *   <li>为每个 chunk 创建 PENDING 任务</li>
     *   <li>逐 chunk 调用 LLM 抽取，记录结果到子表</li>
     *   <li>所有 chunk 抽取完成后，执行实体合并并写入 Neo4j</li>
     * </ol>
     *
     * @param documentId 文档 ID
     * @param groupId    群组 ID
     * @param userId     用户 ID
     * @param chunks     文档切片列表
     * @param fileName   文件名
     */
    public void orchestrate(Long documentId, Long groupId, Long userId,
                            List<DocumentChunkEntity> chunks, String fileName) {
        if (!extractionEnabled || extractionService == null || graphWriteService == null) {
            log.debug("知识图谱抽取未启用，跳过: documentId={}", documentId);
            return;
        }
        if (chunks == null || chunks.isEmpty()) {
            log.warn("无切片可抽取: documentId={}", documentId);
            return;
        }

        log.info("开始三元组抽取编排: documentId={}, groupId={}, chunkCount={}", documentId, groupId, chunks.size());

        // 1. 清理旧记录
        taskMapper.deleteByDocumentId(documentId);

        // 2. 创建 PENDING 任务
        List<TripleExtractionTaskEntity> tasks = createPendingTasks(documentId, groupId, userId, chunks);
        taskMapper.insertBatch(tasks);

        // 3. 逐 chunk 抽取并记录
        List<ExtractionResult> successResults = new ArrayList<>();
        for (int i = 0; i < chunks.size(); i++) {
            DocumentChunkEntity chunk = chunks.get(i);
            TripleExtractionTaskEntity task = tasks.get(i);

            updateTaskStatus(task.getId(), TripleExtractionStatus.EXTRACTING, null, null, null, null, null);

            try {
                ExtractionResult result = extractionService.extractFromChunk(chunk, fileName);
                String tripleJson = serializeResult(result);
                int tripleCount = result != null ? (result.triples() != null ? result.triples().size() : 0) : 0;
                int entityCount = result != null ? (result.entities() != null ? result.entities().size() : 0) : 0;

                updateTaskStatus(task.getId(), TripleExtractionStatus.SUCCESS,
                        tripleJson, tripleCount, entityCount, LocalDateTime.now(), null);

                if (result != null && (result.hasTriples() || result.hasEntities())) {
                    successResults.add(result);
                }
            } catch (Exception e) {
                log.warn("Chunk {} 三元组抽取失败: {}", chunk.getId(), e.getMessage());
                updateTaskStatus(task.getId(), TripleExtractionStatus.FAILED,
                        null, 0, 0, LocalDateTime.now(), e.getMessage());
            }

            if ((i + 1) % 20 == 0 || i + 1 == chunks.size()) {
                log.info("三元组抽取进度: documentId={}, {}/{}", documentId, i + 1, chunks.size());
            }
        }

        log.info("三元组抽取完成: documentId={}, totalChunks={}, successChunks={}",
                documentId, chunks.size(), successResults.size());

        // 4. 全部抽取完成后，执行实体合并并写入图谱
        if (!successResults.isEmpty()) {
            writeToGraph(documentId, groupId, chunks, fileName, successResults);
        } else {
            log.warn("无有效抽取结果，跳过图谱写入: documentId={}", documentId);
        }
    }

    /**
     * 查询文档的三元组抽取进度。
     */
    public TripleExtractionProgressVO getProgress(Long documentId) {
        Map<String, Object> stats = taskMapper.selectProgressByDocumentId(documentId);
        TripleExtractionProgressVO vo = new TripleExtractionProgressVO();
        vo.setDocumentId(documentId);
        vo.setTotalChunks(toInt(stats.get("totalchunks")));
        vo.setSuccessCount(toInt(stats.get("successcount")));
        vo.setFailedCount(toInt(stats.get("failedcount")));
        vo.setExtractingCount(toInt(stats.get("extractingcount")));
        vo.setPendingCount(toInt(stats.get("pendingcount")));
        vo.computeOverallStatus();
        return vo;
    }

    /**
     * 根据文档 ID 从数据库加载 chunks 并执行三元组抽取编排。
     * <p>
     * 用于启动恢复场景：从 DB 加载文档和切片，然后调用 {@link #orchestrate}。
     * </p>
     *
     * @param documentId 文档 ID
     */
    public void orchestrateByDocumentId(Long documentId) {
        if (!extractionEnabled || extractionService == null || graphWriteService == null) {
            log.debug("知识图谱抽取未启用，跳过: documentId={}", documentId);
            return;
        }
        DocumentEntity document = documentMapper.selectById(documentId);
        if (document == null || document.getDelFlag() != null && document.getDelFlag().equals("1")) {
            log.warn("文档不存在或已删除，跳过三元抽取恢复: documentId={}", documentId);
            return;
        }
        List<DocumentChunkEntity> chunks = documentChunkMapper.selectByDocumentId(documentId);
        if (chunks == null || chunks.isEmpty()) {
            log.warn("文档无切片，跳过三元抽取恢复: documentId={}", documentId);
            return;
        }
        orchestrate(documentId, document.getGroupId(), document.getUploaderUserId(),
                chunks, document.getFileName());
    }

    /**
     * 查询所有 READY 状态但三元抽取未完成的文档 ID 列表。
     */
    public List<Long> findDocumentsNeedingExtraction() {
        return taskMapper.selectDocumentsNeedingTripleExtraction();
    }

    // ── 内部方法 ──

    private List<TripleExtractionTaskEntity> createPendingTasks(
            Long documentId, Long groupId, Long userId, List<DocumentChunkEntity> chunks) {
        LocalDateTime now = LocalDateTime.now();
        List<TripleExtractionTaskEntity> tasks = new ArrayList<>(chunks.size());
        for (DocumentChunkEntity chunk : chunks) {
            TripleExtractionTaskEntity task = new TripleExtractionTaskEntity();
            task.setDocumentId(documentId);
            task.setGroupId(groupId);
            task.setUserId(userId);
            task.setChunkId(chunk.getId());
            task.setChunkIndex(chunk.getChunkIndex() != null ? chunk.getChunkIndex() : 0);
            task.setTripleCount(0);
            task.setEntityCount(0);
            task.setStatus(TripleExtractionStatus.PENDING.name());
            task.setCreateTime(now);
            task.setUpdateTime(now);
            tasks.add(task);
        }
        return tasks;
    }

    private void updateTaskStatus(Long taskId, TripleExtractionStatus status,
                                   String tripleJson, Integer tripleCount,
                                   Integer entityCount, LocalDateTime extractedAt,
                                   String errorMessage) {
        LambdaUpdateWrapper<TripleExtractionTaskEntity> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(TripleExtractionTaskEntity::getId, taskId)
                .set(TripleExtractionTaskEntity::getStatus, status.name())
                .set(TripleExtractionTaskEntity::getUpdateTime, LocalDateTime.now());
        if (tripleJson != null) {
            wrapper.set(TripleExtractionTaskEntity::getTripleJson, tripleJson);
        }
        if (tripleCount != null) {
            wrapper.set(TripleExtractionTaskEntity::getTripleCount, tripleCount);
        }
        if (entityCount != null) {
            wrapper.set(TripleExtractionTaskEntity::getEntityCount, entityCount);
        }
        if (extractedAt != null) {
            wrapper.set(TripleExtractionTaskEntity::getExtractedAt, extractedAt);
        }
        if (errorMessage != null) {
            wrapper.set(TripleExtractionTaskEntity::getErrorMessage, errorMessage);
        }
        taskMapper.update(null, wrapper);
    }

    private void writeToGraph(Long documentId, Long groupId,
                              List<DocumentChunkEntity> chunks, String fileName,
                              List<ExtractionResult> results) {
        try {
            // 实体合并消歧
            List<ExtractionResult> normalized = results;
            if (entityMerger != null && !results.isEmpty()) {
                Map<String, String> aliasMap = entityMerger.buildEntityAliasMap(results);
                normalized = results.stream()
                        .map(r -> entityMerger.normalizeResult(r, aliasMap))
                        .toList();
            }

            int totalTriples = normalized.stream().mapToInt(r -> r.triples().size()).sum();
            log.info("开始图谱写入: documentId={}, triples={}", documentId, totalTriples);

            // 写入文档节点
            graphWriteService.saveDocument(
                    String.valueOf(documentId), fileName, String.valueOf(groupId));

            // 写入 Chunk 节点
            for (DocumentChunkEntity chunk : chunks) {
                graphWriteService.saveChunk(chunk.getId(), chunk.getChunkText(),
                        chunk.getChunkIndex() != null ? chunk.getChunkIndex() : 0,
                        documentId, groupId);
            }

            // 写入三元组
            graphWriteService.saveTriples(normalized, groupId);

            log.info("图谱写入完成: documentId={}, groupId={}", documentId, groupId);
        } catch (Exception e) {
            log.warn("图谱写入失败（不影响主流程）: documentId={}, reason={}", documentId, e.getMessage());
        }
    }

    private String serializeResult(ExtractionResult result) {
        if (result == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(Map.of(
                    "triples", result.triples() != null ? result.triples() : List.of(),
                    "entities", result.entities() != null ? result.entities() : List.of()
            ));
        } catch (Exception e) {
            log.warn("序列化抽取结果失败: {}", e.getMessage());
            return null;
        }
    }

    private int toInt(Object value) {
        if (value == null) {
            return 0;
        }
        if (value instanceof Number n) {
            return n.intValue();
        }
        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
