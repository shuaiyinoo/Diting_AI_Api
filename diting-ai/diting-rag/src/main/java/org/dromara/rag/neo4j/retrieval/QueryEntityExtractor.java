package org.dromara.rag.neo4j.retrieval;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * 问题实体识别服务。
 * <p>
 * 使用 LLM 从用户问题中提取关键实体（名词、专有名词、技术术语）。
 * 如果 LLM 调用失败，退化为简单关键词分割。
 * </p>
 *
 * @author Diting-RAG Team
 */
@Service
@Slf4j
public class QueryEntityExtractor {

    private final ChatClient.Builder chatClientBuilder;
    private final JsonMapper jsonMapper;
    private final PromptTemplate queryEntityExtractionPromptTemplate;

    public QueryEntityExtractor(ChatClient.Builder chatClientBuilder,
                                JsonMapper jsonMapper,
                                @Qualifier("queryEntityExtractionPromptTemplate") PromptTemplate queryEntityExtractionPromptTemplate) {
        this.chatClientBuilder = chatClientBuilder;
        this.jsonMapper = jsonMapper;
        this.queryEntityExtractionPromptTemplate = queryEntityExtractionPromptTemplate;
    }

    /**
     * 从用户问题中提取实体。
     *
     * @param question 用户问题
     * @return 实体名称列表
     */
    public List<String> extractEntities(String question) {
        if (question == null || question.isBlank()) {
            return List.of();
        }

        String prompt = queryEntityExtractionPromptTemplate.render(Map.of("question", question));

        try {
            String response = chatClientBuilder.build()
                    .prompt()
                    .user(prompt)
                    .call()
                    .content();

            List<String> entities = parseEntityList(response);
            log.debug("问题实体提取完成: question='{}', entities={}", question, entities);
            return entities;

        } catch (Exception e) {
            log.warn("实体提取失败，退化为关键词分割: {}", e.getMessage());
            // 退化为简单关键词分割
            return Arrays.stream(question.split("[\\s，。？！、：；\"'（）()]+"))
                    .filter(s -> s.length() > 1)
                    .toList();
        }
    }

    /**
     * 解析 LLM 返回的 JSON 数组。
     * <p>
     * 优先使用 JSON 解析器处理（实体名含逗号、引号时不会切碎），
     * 失败时降级为朴素分隔符切分。
     * </p>
     */
    private List<String> parseEntityList(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }

        // 去除可能的 markdown 标记
        String cleaned = json.trim()
                .replaceAll("```json", "")
                .replaceAll("```", "")
                .trim();

        // 截取首尾方括号之间的内容，容忍 LLM 输出的前后噪音
        int start = cleaned.indexOf('[');
        int end = cleaned.lastIndexOf(']');
        if (start >= 0 && end > start) {
            String arrayPart = cleaned.substring(start, end + 1);
            try {
                JsonNode node = jsonMapper.readTree(arrayPart);
                if (node.isArray()) {
                    List<String> entities = new ArrayList<>();
                    for (JsonNode item : node) {
                        String value = item.isTextual() ? item.asString() : item.toString();
                        if (value != null && !value.isBlank()) {
                            entities.add(value.trim());
                        }
                    }
                    return entities;
                }
            } catch (Exception e) {
                log.debug("实体列表 JSON 解析失败，降级为朴素切分: {}", e.getMessage());
            }
        }

        // 降级：按行分割
        return Arrays.stream(cleaned.split("\n"))
                .map(s -> s.replaceAll("[\"\\[\\]\\-\\d.]", "").trim())
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
