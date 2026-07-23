package org.dromara.rag.neo4j.extraction;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import lombok.extern.slf4j.Slf4j;
import org.dromara.rag.ingestion.model.entity.DocumentChunkEntity;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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

    private final ChatClient.Builder chatClientBuilder;
    private final JsonMapper jsonMapper;
    private final PromptTemplate tripleExtractionSystemPromptTemplate;
    private final PromptTemplate tripleExtractionUserPromptTemplate;

    @Value("${graphrag.neo4j.extraction.max-retries:3}")
    private int maxRetries;

    public TripleExtractionService(ChatClient.Builder chatClientBuilder,
                                    JsonMapper jsonMapper,
                                    @Qualifier("tripleExtractionSystemPromptTemplate") PromptTemplate tripleExtractionSystemPromptTemplate,
                                    @Qualifier("tripleExtractionUserPromptTemplate") PromptTemplate tripleExtractionUserPromptTemplate) {
        this.chatClientBuilder = chatClientBuilder;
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

        List<ExtractionResult> results = new ArrayList<>();
        for (DocumentChunkEntity chunk : chunks) {
            ExtractionResult result = extractFromChunk(chunk, fileName);
            // 即使没有三元组，仅有实体的结果也保留（用于建立 MENTIONS 关系，保证图谱召回可达）
            if (result.hasTriples() || result.hasEntities()) {
                results.add(result);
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
        ChatClient chatClient = chatClientBuilder.build();

        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                String response = chatClient.prompt()
                        .system(tripleExtractionSystemPromptTemplate.render(Map.of()))
                        .user(userPrompt)
                        .call()
                        .content();

                // 清理可能的 markdown 包裹
                if (response != null) {
                    response = response.trim();
                    if (response.startsWith("```json")) {
                        response = response.substring(7);
                    }
                    if (response.startsWith("```")) {
                        response = response.substring(3);
                    }
                    if (response.endsWith("```")) {
                        response = response.substring(0, response.length() - 3);
                    }
                    response = response.trim();
                }

                return response;

            } catch (Exception e) {
                log.warn("LLM 调用失败 (尝试 {}/{}): {}", attempt, maxRetries, e.getMessage());
                if (attempt == maxRetries) {
                    throw new RuntimeException("LLM 调用失败，已重试 " + maxRetries + " 次", e);
                }
                // 指数退避
                try {
                    Thread.sleep((long) (1000 * Math.pow(2, attempt - 1)));
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException(ie);
                }
            }
        }
        throw new RuntimeException("LLM 调用失败");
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
