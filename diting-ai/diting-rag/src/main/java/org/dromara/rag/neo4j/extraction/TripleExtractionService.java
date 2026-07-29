package org.dromara.rag.neo4j.extraction;

import org.springframework.beans.factory.annotation.Qualifier;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import lombok.extern.slf4j.Slf4j;
import org.dromara.rag.ingestion.model.entity.DocumentChunkEntity;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.ExecutionException;

/**
 * 三元组抽取服务。
 * <p>
 * 使用 LLM 从文档 chunk 中抽取实体和关系三元组。
 * 支持批量抽取，带重试机制和错误隔离。
 * </p>
 *
 * @author Diting-RAG Team
 */
@Service
@Slf4j
public class TripleExtractionService {

    /** 三元组抽取专用客户端：使用本地 Ollama 模型（qwen3:4b-instruct-2507-q4_K_M），与全局 OpenAI/DeepSeek 链路隔离 */
    private final ChatClient chatClient;
    private final JsonMapper jsonMapper;
    private final PromptTemplate tripleExtractionSystemPromptTemplate;
    private final PromptTemplate tripleExtractionUserPromptTemplate;

    @Value("${graphrag.neo4j.extraction.max-retries:3}")
    private int maxRetries;

    /** 并发抽取批大小（同时发起的 LLM 调用数），对应配置 {@code graphrag.neo4j.extraction.batch-size} */
    @Value("${graphrag.neo4j.extraction.batch-size:5}")
    private int batchSize;

    /** 单次 LLM 调用超时时间（秒），防止 DeepSeek 等端点不可达时无限阻塞 */
    @Value("${graphrag.neo4j.extraction.call-timeout-seconds:60}")
    private int callTimeoutSeconds;

    /** 执行 LLM 调用的共享线程池，隔离于抽取并发池，便于对单次调用施加超时 */
    private static final ExecutorService LLM_EXECUTOR = Executors.newFixedThreadPool(8, runnable -> {
        Thread t = new Thread(runnable, "graph-llm-call");
        t.setDaemon(true);
        return t;
    });

    public TripleExtractionService(@Qualifier("tripleExtractionOllamaChatModel") ChatModel ollamaChatModel,
                                    JsonMapper jsonMapper,
                                    @Qualifier("tripleExtractionSystemPromptTemplate") PromptTemplate tripleExtractionSystemPromptTemplate,
                                    @Qualifier("tripleExtractionUserPromptTemplate") PromptTemplate tripleExtractionUserPromptTemplate) {
        // 直接使用本地 Ollama 模型构建专用 ChatClient，避免占用全局默认的 OpenAI/DeepSeek 链路
        this.chatClient = ChatClient.create(ollamaChatModel);
        this.jsonMapper = jsonMapper;
        this.tripleExtractionSystemPromptTemplate = tripleExtractionSystemPromptTemplate;
        this.tripleExtractionUserPromptTemplate = tripleExtractionUserPromptTemplate;
    }

    /**
     * 从单个 chunk 抽取三元组。
     *
     * @param chunk   文档切片实体
     * @param fileName 文件名
     * @return 抽取结果
     */
    public ExtractionResult extractFromChunk(DocumentChunkEntity chunk, String fileName) {
        if (chunk == null || chunk.getChunkText() == null || chunk.getChunkText().isBlank()) {
            return ExtractionResult.empty(
                    chunk != null ? chunk.getId() : null,
                    fileName,
                    chunk != null ? chunk.getChunkText() : "");
        }

        String userPrompt = tripleExtractionUserPromptTemplate.render(Map.of(
                "sourceDoc", fileName,
                "chunkIndex", chunk.getChunkIndex() != null ? chunk.getChunkIndex() : 0,
                "chunkText", chunk.getChunkText()));

        try {
            String response = callLlmWithRetry(userPrompt);
            return parseExtractionResult(response, chunk.getId(), fileName, chunk.getChunkText());
        } catch (Exception e) {
            log.warn("Chunk {} 三元组抽取失败: {}", chunk.getId(), e.getMessage());
            return ExtractionResult.empty(chunk.getId(), fileName, chunk.getChunkText());
        }
    }

    /**
     * 批量抽取三元组。
     * <p>
     * 每个 chunk 独立抽取，失败的 chunk 跳过，不影响整体流程。
     * </p>
     *
     * @param chunks   文档切片列表
     * @param fileName 文件名
     * @return 抽取结果列表（包含有效三元组或实体的结果）
     */
    public List<ExtractionResult> extractFromChunks(List<DocumentChunkEntity> chunks, String fileName) {
        if (chunks == null || chunks.isEmpty()) {
            return List.of();
        }

        // 严格串行抽取：本地 Ollama 模型（qwen3:4b）并发调用会卡死，
        // 必须做完一个再发下一个。batch-size 仅作兼容保留，实际并发度恒为 1。
        List<ExtractionResult> results = new ArrayList<>();
        int completed = 0;
        for (DocumentChunkEntity chunk : chunks) {
            try {
                ExtractionResult result = extractFromChunk(chunk, fileName);
                // 即使没有三元组，仅有实体的结果也保留（用于建立 MENTIONS 关系，保证图谱召回可达）
                if (result != null && (result.hasTriples() || result.hasEntities())) {
                    results.add(result);
                }
            } catch (Exception e) {
                log.warn("Chunk {} 三元组抽取任务异常: {}", chunk.getId(), e.getMessage());
            }
            if (++completed % 20 == 0 || completed == chunks.size()) {
                log.info("图谱三元组抽取进度: {}/{}", completed, chunks.size());
            }
        }

        log.info("批量三元组抽取完成: fileName={}, totalChunks={}, successChunks={}, totalTriples={}",
                fileName, chunks.size(), results.size(),
                results.stream().mapToInt(r -> r.triples().size()).sum());

        return results;
    }

    /**
     * 调用 LLM 并处理重试。
     */
    private String callLlmWithRetry(String userPrompt) {
        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                // 在独立线程执行阻塞式 LLM 调用，并对单次调用施加超时，避免端点不可达时无限挂起
                String response = CompletableFuture.supplyAsync(() -> chatClient.prompt()
                                .system(tripleExtractionSystemPromptTemplate.render(Map.of()))
                                .user(userPrompt)
                                .call()
                                .content(), LLM_EXECUTOR)
                        .get(callTimeoutSeconds, TimeUnit.SECONDS);

                // 清理可能的 markdown 包裹与 qwen3 的思考链标签
                if (response != null) {
                    response = cleanLlmResponse(response);
                }

                return response;

            } catch (TimeoutException te) {
                log.warn("LLM 调用超时 (尝试 {}/{}): {}s", attempt, maxRetries, callTimeoutSeconds);
                if (attempt == maxRetries) {
                    throw new RuntimeException("LLM 调用超时（" + callTimeoutSeconds + "s）", te);
                }
                backoff(attempt);
            } catch (ExecutionException ee) {
                Throwable cause = ee.getCause() != null ? ee.getCause() : ee;
                log.warn("LLM 调用失败 (尝试 {}/{}): {}", attempt, maxRetries, cause.getMessage());
                if (attempt == maxRetries) {
                    throw new RuntimeException("LLM 调用失败，已重试 " + maxRetries + " 次", cause);
                }
                backoff(attempt);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                throw new RuntimeException(ie);
            }
        }
        throw new RuntimeException("LLM 调用失败");
    }

    /**
     * 清理 LLM 返回的字符串：剥离 markdown 代码块围栏与 qwen3 的 {@code <think>...</think>} 思考链。
     * 三元组抽取依赖纯净 JSON，思考链与代码围栏都会导致解析失败。
     */
    private String cleanLlmResponse(String response) {
        String cleaned = response.trim();
        // 去除 qwen3 思考链标签（含标签间任意内容）
        cleaned = cleaned.replaceAll("(?s)<think>.*?</think>", "");
        // 去除 markdown 代码块围栏
        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substring(7);
        }
        if (cleaned.startsWith("```")) {
            cleaned = cleaned.substring(3);
        }
        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substring(0, cleaned.length() - 3);
        }
        return cleaned.trim();
    }

    /** 指数退避等待 */
    private void backoff(int attempt) {
        try {
            Thread.sleep((long) (1000 * Math.pow(2, attempt - 1)));
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(ie);
        }
    }

    /**
     * 解析 LLM 返回的 JSON。
     */
    private ExtractionResult parseExtractionResult(String jsonResponse, Long chunkId,
                                                    String sourceDoc, String chunkText) {
        if (jsonResponse == null || jsonResponse.isBlank()) {
            return ExtractionResult.empty(chunkId, sourceDoc, chunkText);
        }

        try {
            JsonNode root = jsonMapper.readTree(jsonResponse);

            // 解析实体列表
            List<String> entities = new ArrayList<>();
            JsonNode entitiesNode = root.path("entities");
            if (entitiesNode.isArray()) {
                for (JsonNode entity : entitiesNode) {
                    String name = entity.path("name").asString();
                    if (name != null && !name.isBlank()) {
                        entities.add(name.trim());
                    }
                }
            }

            // 解析三元组列表
            List<Triple> triples = new ArrayList<>();
            JsonNode triplesNode = root.path("triples");
            if (triplesNode.isArray()) {
                for (JsonNode t : triplesNode) {
                    Triple triple = new Triple(
                            t.path("head").asString(""),
                            t.path("headType").asString("Concept"),
                            t.path("relation").asString("related_to"),
                            t.path("tail").asString(""),
                            t.path("tailType").asString("Concept"),
                            t.path("confidence").asDouble(0.8)
                    );
                    // 只保留有效三元组
                    if (triple.isValid()) {
                        triples.add(triple);
                    }
                }
            }

            return new ExtractionResult(chunkId, sourceDoc, chunkText, triples, entities);

        } catch (Exception e) {
            log.error("JSON 解析失败: chunkId={}, error={}", chunkId, e.getMessage());
            return ExtractionResult.empty(chunkId, sourceDoc, chunkText);
        }
    }
}
