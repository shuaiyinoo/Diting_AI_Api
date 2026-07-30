package org.dromara.rag.neo4j.extraction;

import io.github.haibiiin.json.repair.JSONRepair;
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
     * <p>
     * 先调用 LLM 获取原始 JSON，若解析失败则自动修复常见 JSON 语法错误重试；
     * 若修复后仍无法解析，则追加一条格式纠正提示让 LLM 重新输出一次。
     * </p>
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
            // 第一次 LLM 调用 + 全链路 JSON 修复（含正则兜底提取）
            String response = callLlmWithRetry(userPrompt);
            ExtractionResult result = tryParseWithRepair(response, chunk.getId(), fileName, chunk.getChunkText());
            if (result != null) {
                return result;
            }

            // 所有本地修复方案（含正则兜底）均失败 → 最后才用 LLM 自修复
            log.info("Chunk {} 所有本地修复方案均失败，发送损坏 JSON 让模型自行修复", chunk.getId());
            String fixedResponse = callLlmFixJson(response);
            ExtractionResult fixedResult = tryParseWithRepair(
                    fixedResponse, chunk.getId(), fileName, chunk.getChunkText());
            if (fixedResult != null) {
                log.info("Chunk {} 模型自修复成功", chunk.getId());
                return fixedResult;
            }

            log.warn("Chunk {} 解析+自修复均失败，放弃该 chunk", chunk.getId());
            return ExtractionResult.empty(chunk.getId(), fileName, chunk.getChunkText());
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
     * 清理 LLM 返回的字符串：剥离思考链、markdown 围栏，并处理中文标点。
     * <p>JSON 结构修复交给 {@link #repairJsonWithLib(String)} 由 json-repair 库处理。</p>
     */
    private String cleanLlmResponse(String response) {
        if (response == null || response.isBlank()) {
            return "";
        }
        String cleaned = response.trim();

        // 去除 qwen3 思考链标签（含标签间任意内容）
        cleaned = cleaned.replaceAll("(?s)<think>.*?</think>", "");
        // 去除 qwen3 可能输出的不配对 <think> 开头
        cleaned = cleaned.replaceAll("(?s)^<think>.*?(?=\\{|\\[|\\s*$)", "");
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
        // 替换 qwen3 常见的中文标点混入
        cleaned = cleaned.replace('\u201C', '"')
                .replace('\u201D', '"')
                .replace('\u2018', '\'')
                .replace('\u2019', '\'')
                .replace('\uFF0C', ',')
                .replace('\uFF1A', ':');

        return cleaned.trim();
    }

    /**
     * 使用 json-repair 库修复 JSON 结构错误（缺括号、多余逗号、未转义引号等）。
     * <p>该库专为 LLM 输出设计，覆盖能力远超市面手写正则方案。</p>
     */
    private String repairJsonWithLib(String json) {
        if (json == null || json.isBlank()) {
            return json;
        }
        try {
            return new JSONRepair().handle(json);
        } catch (Exception e) {
            log.warn("json-repair 库修复异常: {}", e.getMessage());
            return json;
        }
    }

    /**
     * 增强正则修复：针对 qwen3 小模型常见的 JSON 语法错误进行更全面的修复。
     * <p>
     * 覆盖场景：
     * <ul>
     *   <li>缺冒号："key" "val" → "key": "val"</li>
     *   <li>数组对象间缺逗号：}{ → },{</li>
     *   <li>数组对象间误用冒号：}:{ → },{</li>
     *   <li>尾逗号：,] / ,}</li>
     *   <li>缺外层花括号</li>
     *   <li>单引号 → 双引号</li>
     *   <li>未加引号的 key：{head: → {"head":</li>
     *   <li>数组中对象缺左花括号：检测 "key": 模式前无 { 的情况</li>
     *   <li>多余的冒号分隔：} : → },</li>
     *   <li>值后缺逗号：} "key" → }, "key"</li>
     * </ul>
     */
    private String repairJsonEnhanced(String json) {
        if (json == null || json.isBlank()) {
            return json;
        }
        String repaired = json;

        // 1. 单引号 → 双引号（仅在 key/value 上下文）
        repaired = repaired.replace("'", "\"");

        // 2. 未加引号的 key：{head: → {"head":  和  , head: → , "head":
        repaired = repaired.replaceAll("(\\{|,\\s*)([\\w\\u4e00-\\u9fff]+)\\s*:", "$1\"$2\":");

        // 3. 缺冒号："key" "val" → "key": "val"
        repaired = repaired.replaceAll("\"([\\w\\u4e00-\\u9fff]+)\"\\s+\"", "\"$1\": \"");

        // 4. 值后缺逗号（字符串值后直接跟引号 key）：} "key" → }, "key"  和  " "key" → ", "key"
        repaired = repaired.replaceAll("(\"|\\})\\s*(\"[\\w\\u4e00-\\u9fff]+\"\\s*:)", "$1, $2");

        // 5. 数组内对象间缺逗号：}{ → },{  和  } { → }, {
        repaired = repaired.replaceAll("\\}\\s*\\{", "}, {");
        // 6. 数组内误写冒号：}:{ → },{
        repaired = repaired.replaceAll("\\}\\s*:\\s*\\{", "}, {");

        // 7. 尾逗号：,] → ]  /  ,} → }
        repaired = repaired.replaceAll(",\\s*]", "]");
        repaired = repaired.replaceAll(",\\s*}", "}");

        // 8. 数组元素间缺逗号（字符串值后直接跟字符串值）："val" "val" → "val", "val"
        repaired = repaired.replaceAll("\"\\s+\"", "\", \"");

        // 9. 缺外层花括号
        if (!repaired.startsWith("{") || !repaired.endsWith("}")) {
            if (!repaired.startsWith("{")) {
                repaired = "{" + repaired;
            }
            if (!repaired.endsWith("}")) {
                repaired = repaired + "}";
            }
        }

        // 10. 修复数组中对象缺左花括号的情况
        //    模式：, "head": → , {"head":  以及  [ "head": → [ {"head":
        repaired = repaired.replaceAll("([,\\[])\\s*\"(head|headType|relation|tail|tailType|confidence|name|type)\":",
                "$1 {\"$2\":");

        return repaired;
    }

    /**
     * 括号平衡修复：通过扫描字符流自动补全缺失的括号。
     * <p>
     * 逐字符扫描，维护栈来跟踪未闭合的括号，在字符串结束时补全所有未闭合的括号。
     * 同时处理字符串内部、转义字符等上下文。
     * </p>
     */
    private String repairJsonBracketBalance(String json) {
        if (json == null || json.isBlank()) {
            return json;
        }

        StringBuilder sb = new StringBuilder(json);
        java.util.Deque<Character> stack = new java.util.ArrayDeque<>();
        boolean inString = false;
        boolean escaped = false;

        for (int i = 0; i < sb.length(); i++) {
            char ch = sb.charAt(i);

            if (escaped) {
                escaped = false;
                continue;
            }

            if (ch == '\\' && inString) {
                escaped = true;
                continue;
            }

            if (ch == '"') {
                inString = !inString;
                continue;
            }

            if (inString) {
                continue;
            }

            // 忽略空白字符
            if (Character.isWhitespace(ch)) {
                continue;
            }

            if (ch == '{' || ch == '[') {
                stack.push(ch);
            } else if (ch == '}') {
                // 弹出直到匹配的 {
                while (!stack.isEmpty() && stack.peek() != '{' && stack.peek() != '[') {
                    stack.pop();
                }
                if (!stack.isEmpty()) {
                    stack.pop();
                }
            } else if (ch == ']') {
                while (!stack.isEmpty() && stack.peek() != '[' && stack.peek() != '{') {
                    stack.pop();
                }
                if (!stack.isEmpty()) {
                    stack.pop();
                }
            }
        }

        // 补全所有未闭合的括号
        while (!stack.isEmpty()) {
            char unclosed = stack.pop();
            if (unclosed == '{') {
                sb.append('}');
            } else if (unclosed == '[') {
                sb.append(']');
            }
        }

        return sb.toString();
    }

    // ── 正则兜底提取 ──

    /** 匹配 "key": "value" 或 "key":"value" 模式 */
    private static final Pattern KEY_VALUE_PATTERN =
            Pattern.compile("\"(\\w+)\"\\s*:\\s*\"([^\"]*?)\"");
    /** 匹配 "key": number 模式 */
    private static final Pattern KEY_NUMBER_PATTERN =
            Pattern.compile("\"(\\w+)\"\\s*:\\s*([0-9.]+)");

    /**
     * 正则兜底提取：当 JSON 完全无法修复时，直接用正则从原始文本中提取 entities 和 triples。
     * <p>
     * 策略：
     * <ol>
     *   <li>将文本按对象边界分割（通过 "head" 或 "name" 等关键字定位对象起始）</li>
     *   <li>对每个片段提取 key-value 对</li>
     *   <li>根据 key 名称判断是 entity 还是 triple</li>
     * </ol>
     */
    private ExtractionResult extractByRegex(String text, Long chunkId,
                                              String sourceDoc, String chunkText) {
        if (text == null || text.isBlank()) {
            return null;
        }

        List<Triple> triples = new ArrayList<>();
        List<String> entities = new ArrayList<>();

        // 尝试提取 triples：查找包含 "head" 和 "tail" 的片段
        // 先按 "head" 分割，每段应该包含一个 triple 的信息
        String[] segments = text.split("(?=\\{\"?head\"?\\s*:|\"head\"\\s*:)");
        for (String segment : segments) {
            Map<String, String> fields = extractFields(segment);
            String head = fields.get("head");
            String tail = fields.get("tail");
            if (head != null && !head.isBlank() && tail != null && !tail.isBlank()) {
                Triple triple = new Triple(
                        head,
                        fields.getOrDefault("headType", "Concept"),
                        fields.getOrDefault("relation", "related_to"),
                        tail,
                        fields.getOrDefault("tailType", "Concept"),
                        parseConfidence(fields.get("confidence"))
                );
                if (triple.isValid()) {
                    triples.add(triple);
                }
            }
        }

        // 提取 entities：查找包含 "name" 和 "type" 的片段
        String[] entitySegments = text.split("(?=\\{\"?name\"?\\s*:|\"name\"\\s*:)");
        for (String segment : entitySegments) {
            Map<String, String> fields = extractFields(segment);
            String name = fields.get("name");
            if (name != null && !name.isBlank()) {
                entities.add(name.trim());
            }
        }

        // 如果上面的分割没提取到，尝试更宽松的提取
        if (triples.isEmpty() && entities.isEmpty()) {
            return extractByLooseRegex(text, chunkId, sourceDoc, chunkText);
        }

        return new ExtractionResult(chunkId, sourceDoc, chunkText, triples, entities);
    }

    /**
     * 从文本片段中提取所有 key-value 对。
     */
    private Map<String, String> extractFields(String segment) {
        Map<String, String> fields = new java.util.LinkedHashMap<>();
        Matcher m = KEY_VALUE_PATTERN.matcher(segment);
        while (m.find()) {
            String key = m.group(1);
            String value = m.group(2).trim();
            if (!value.isEmpty()) {
                fields.putIfAbsent(key, value);
            }
        }
        // 提取数字值（如 confidence）
        Matcher numM = KEY_NUMBER_PATTERN.matcher(segment);
        while (numM.find()) {
            String key = numM.group(1);
            String value = numM.group(2).trim();
            fields.putIfAbsent(key, value);
        }
        return fields;
    }

    /**
     * 更宽松的正则提取：直接从全文搜索所有 key-value 对。
     */
    private ExtractionResult extractByLooseRegex(String text, Long chunkId,
                                                   String sourceDoc, String chunkText) {
        List<Triple> triples = new ArrayList<>();
        List<String> entities = new ArrayList<>();

        // 提取所有 head/tail 对
        Matcher headM = Pattern.compile("\"head\"\\s*:\\s*\"([^\"]*?)\"").matcher(text);
        Matcher tailM = Pattern.compile("\"tail\"\\s*:\\s*\"([^\"]*?)\"").matcher(text);
        Matcher headTypeM = Pattern.compile("\"headType\"\\s*:\\s*\"([^\"]*?)\"").matcher(text);
        Matcher relationM = Pattern.compile("\"relation\"\\s*:\\s*\"([^\"]*?)\"").matcher(text);
        Matcher tailTypeM = Pattern.compile("\"tailType\"\\s*:\\s*\"([^\"]*?)\"").matcher(text);
        Matcher confidenceM = Pattern.compile("\"confidence\"\\s*:\\s*([0-9.]+)").matcher(text);

        java.util.List<String> heads = new java.util.ArrayList<>();
        java.util.List<String> tails = new java.util.ArrayList<>();
        java.util.List<String> headTypes = new java.util.ArrayList<>();
        java.util.List<String> relations = new java.util.ArrayList<>();
        java.util.List<String> tailTypes = new java.util.ArrayList<>();
        java.util.List<String> confidences = new java.util.ArrayList<>();

        while (headM.find()) heads.add(headM.group(1).trim());
        while (tailM.find()) tails.add(tailM.group(1).trim());
        while (headTypeM.find()) headTypes.add(headTypeM.group(1).trim());
        while (relationM.find()) relations.add(relationM.group(1).trim());
        while (tailTypeM.find()) tailTypes.add(tailTypeM.group(1).trim());
        while (confidenceM.find()) confidences.add(confidenceM.group(1).trim());

        int tripleCount = Math.min(heads.size(), tails.size());
        for (int i = 0; i < tripleCount; i++) {
            Triple triple = new Triple(
                    heads.get(i),
                    i < headTypes.size() ? headTypes.get(i) : "Concept",
                    i < relations.size() ? relations.get(i) : "related_to",
                    tails.get(i),
                    i < tailTypes.size() ? tailTypes.get(i) : "Concept",
                    i < confidences.size() ? parseConfidence(confidences.get(i)) : 0.8
            );
            if (triple.isValid()) {
                triples.add(triple);
            }
        }

        // 提取 entities
        Matcher nameM = Pattern.compile("\"name\"\\s*:\\s*\"([^\"]*?)\"").matcher(text);
        while (nameM.find()) {
            String name = nameM.group(1).trim();
            if (!name.isEmpty()) {
                entities.add(name);
            }
        }

        if (triples.isEmpty() && entities.isEmpty()) {
            return null;
        }

        return new ExtractionResult(chunkId, sourceDoc, chunkText, triples, entities);
    }

    /** 解析置信度字符串，失败时返回 0.8 */
    private double parseConfidence(String value) {
        if (value == null || value.isBlank()) {
            return 0.8;
        }
        try {
            double d = Double.parseDouble(value.trim());
            return Math.max(0.0, Math.min(1.0, d));
        } catch (NumberFormatException e) {
            return 0.8;
        }
    }

    /** 若修复后的字符串与原始不同则尝试解析，成功返回结果，失败返回 null */
    private ExtractionResult tryParseRepaired(String repaired, String original, Long chunkId,
                                              String sourceDoc, String chunkText) {
        if (repaired.equals(original)) {
            return null;
        }
        ExtractionResult parsed = doParse(repaired, chunkId, sourceDoc, chunkText);
        if (parsed != null) {
            log.info("Chunk {} JSON 修复成功", chunkId);
        }
        return parsed;
    }

    /**
     * 尝试解析 JSON：先直接解析，失败后依次走 json-repair 库 → 增强正则修复 → 括号平衡 → 正则兜底提取。
     * <p>返回 {@code null} 表示所有修复方案均失败。</p>
     */
    private ExtractionResult tryParseWithRepair(String raw, Long chunkId,
                                                 String sourceDoc, String chunkText) {
        String cleaned = cleanLlmResponse(raw);
        // 直接解析
        ExtractionResult result = doParse(cleaned, chunkId, sourceDoc, chunkText);
        if (result != null) {
            return result;
        }
        // json-repair 库修复后再试
        log.info("Chunk {} 直接解析失败，使用 json-repair 库修复", chunkId);
        ExtractionResult libResult = tryParseRepaired(
                repairJsonWithLib(cleaned), cleaned, chunkId, sourceDoc, chunkText);
        if (libResult != null) {
            return libResult;
        }
        // 增强正则修复
        log.info("Chunk {} json-repair 未起效，使用增强正则修复", chunkId);
        ExtractionResult enhancedResult = tryParseRepaired(
                repairJsonEnhanced(cleaned), cleaned, chunkId, sourceDoc, chunkText);
        if (enhancedResult != null) {
            return enhancedResult;
        }
        // 括号平衡修复
        log.info("Chunk {} 增强正则未起效，使用括号平衡修复", chunkId);
        ExtractionResult balancedResult = tryParseRepaired(
                repairJsonBracketBalance(cleaned), cleaned, chunkId, sourceDoc, chunkText);
        if (balancedResult != null) {
            return balancedResult;
        }
        // 最终兜底：正则提取 entities 和 triples
        log.info("Chunk {} 所有 JSON 修复方案均失败，使用正则兜底提取", chunkId);
        ExtractionResult fallbackResult = extractByRegex(cleaned, chunkId, sourceDoc, chunkText);
        if (fallbackResult != null && (fallbackResult.hasTriples() || fallbackResult.hasEntities())) {
            log.info("Chunk {} 正则兜底提取成功: triples={}, entities={}",
                    chunkId, fallbackResult.triples().size(), fallbackResult.entities().size());
            return fallbackResult;
        }
        return null;
    }

    /**
     * 执行 Jackson 解析，解析失败时记录原始返回内容（便于排查）。
     * <p>返回 {@code null} 表示解析失败。</p>
     */
    private ExtractionResult doParse(String jsonStr, Long chunkId,
                                      String sourceDoc, String chunkText) {
        if (jsonStr == null || jsonStr.isBlank()) {
            return null;
        }
        try {
            JsonNode root = jsonMapper.readTree(jsonStr);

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
                    if (triple.isValid()) {
                        triples.add(triple);
                    }
                }
            }

            return new ExtractionResult(chunkId, sourceDoc, chunkText, triples, entities);

        } catch (Exception e) {
            // 记录错误
            log.error("JSON 解析失败: chunkId={}, error={}, 原始LLM返回={}",chunkId, e.getMessage(), jsonStr);
            return null;
        }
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
     * 将损坏的 JSON 字符串发给 Ollama，让模型自行修复语法错误后返回正确 JSON。
     * <p>利用模型对自己输出内容的"自认知"能力修复格式问题，是最后的兜底方案。</p>
     * <p>使用极简 prompt 避免模型重新生成内容导致信息丢失。</p>
     *
     * @param brokenJson 格式有问题的 JSON 字符串
     * @return 修复后的 JSON 字符串，失败时返回空串
     */
    private String callLlmFixJson(String brokenJson) {
        if (brokenJson == null || brokenJson.isBlank()) {
            return "";
        }
        try {
            String prompt = "以下是一段格式有误的 JSON 数据，请修复其中的语法错误（如缺少逗号、多余冒号、中文标点等），"
                    + "然后输出一段语法完全正确的 JSON。不要修改数据结构，不要添加任何解释或额外文字。\n\n"
                    + brokenJson;
            String response = CompletableFuture.supplyAsync(() -> chatClient.prompt()
                            .user(prompt)
                            .call()
                            .content(), LLM_EXECUTOR)
                    .get(callTimeoutSeconds, TimeUnit.SECONDS);
            return response != null ? cleanLlmResponse(response) : "";
        } catch (Exception e) {
            log.warn("JSON 自修复 LLM 调用失败: {}", e.getMessage());
            return "";
        }
    }
}
