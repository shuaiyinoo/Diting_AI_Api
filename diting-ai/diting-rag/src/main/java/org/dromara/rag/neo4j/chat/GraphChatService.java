package org.dromara.rag.neo4j.chat;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.dromara.rag.document.mapper.DocumentMapper;
import org.dromara.rag.document.model.entity.DocumentEntity;
import org.dromara.rag.neo4j.model.vo.GraphChatVO;
import org.dromara.rag.neo4j.model.vo.GraphVisualizationVO;
import org.dromara.rag.neo4j.retrieval.GraphHit;
import org.dromara.rag.neo4j.retrieval.GraphRetrievalResult;
import org.dromara.rag.neo4j.retrieval.GraphRetrievalService;
import org.dromara.rag.qa.model.vo.AskQuestionResponse;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 图谱问答服务。
 * <p>
 * 编排流程：图谱检索（{@link GraphRetrievalService}）→ 上下文组装（实体 + 关系 + 片段）
 * → LLM 生成答案 → 返回回答、引用与可视化数据。
 * 与知识库问答（三路融合）不同，本服务仅使用图谱通道，突出实体关系脉络。
 * </p>
 *
 * @author Diting-RAG Team
 */
@Service
@Slf4j
@ConditionalOnProperty(name = "graphrag.neo4j.enabled", havingValue = "true")
public class GraphChatService {

    /** 参与生成上下文的文档片段上限 */
    private static final int CONTEXT_CHUNK_LIMIT = 5;
    /** 单个片段进入上下文的最大长度 */
    private static final int CONTEXT_CHUNK_MAX_LENGTH = 400;
    /** 参与可视化的关系路径上限 */
    private static final int VISUALIZATION_PATH_LIMIT = 60;

    private final ChatClient.Builder chatClientBuilder;
    private final GraphRetrievalService graphRetrievalService;
    private final DocumentMapper documentMapper;
    private final PromptTemplate graphChatSystemPromptTemplate;
    private final PromptTemplate graphChatUserPromptTemplate;

    public GraphChatService(ChatClient.Builder chatClientBuilder,
                            GraphRetrievalService graphRetrievalService,
                            DocumentMapper documentMapper,
                            @Qualifier("graphChatSystemPromptTemplate") PromptTemplate graphChatSystemPromptTemplate,
                            @Qualifier("graphChatUserPromptTemplate") PromptTemplate graphChatUserPromptTemplate) {
        this.chatClientBuilder = chatClientBuilder;
        this.graphRetrievalService = graphRetrievalService;
        this.documentMapper = documentMapper;
        this.graphChatSystemPromptTemplate = graphChatSystemPromptTemplate;
        this.graphChatUserPromptTemplate = graphChatUserPromptTemplate;
    }

    /**
     * 问题驱动的图谱检索可视化（不调用 LLM，仅返回节点与边）。
     *
     * @param groupId  群组 ID
     * @param question 检索问题
     * @return 图谱可视化数据
     */
    public GraphVisualizationVO retrieveVisualization(Long groupId, String question) {
        GraphRetrievalResult result = graphRetrievalService.retrieve(groupId, question);
        if (!result.hasResults() && result.matchedEntities().isEmpty()) {
            return GraphVisualizationVO.empty();
        }
        return buildVisualization(result);
    }

    /**
     * 图谱问答入口。
     *
     * @param groupId  群组 ID（限定图谱范围）
     * @param question 用户问题
     * @return 图谱问答结果（含引用与可视化数据）
     */
    public GraphChatVO chat(Long groupId, String question) {
        long startMs = System.currentTimeMillis();

        GraphRetrievalResult result = graphRetrievalService.retrieve(groupId, question);
        if (!result.hasResults()) {
            log.info("图谱问答未命中: groupId={}, question={}", groupId, question);
            return GraphChatVO.unanswered("知识图谱中暂未收录与该问题相关的实体信息，请尝试换一种问法，或先在知识库中上传相关文档。");
        }

        String userPrompt = graphChatUserPromptTemplate.render(Map.of(
                "question", question,
                "entityContext", buildEntityContext(result.matchedEntities()),
                "relationContext", buildRelationContext(result.paths()),
                "chunkContext", buildChunkContext(result.graphHits())));

        String answer;
        try {
            ChatClient chatClient = chatClientBuilder.build();
            answer = chatClient.prompt()
                    .system(graphChatSystemPromptTemplate.render(Map.of()))
                    .user(userPrompt)
                    .call()
                    .content();
        } catch (Exception e) {
            log.error("图谱问答 LLM 调用失败: groupId={}, error={}", groupId, e.getMessage(), e);
            return GraphChatVO.unanswered("回答生成失败，请稍后重试。");
        }

        List<AskQuestionResponse.Citation> citations = buildCitations(result.graphHits());
        GraphVisualizationVO graph = buildVisualization(result);

        return new GraphChatVO(
                true,
                answer,
                citations,
                graph,
                System.currentTimeMillis() - startMs);
    }

    // ==================== 上下文组装 ====================

    private String buildEntityContext(List<GraphRetrievalResult.MatchedEntity> entities) {
        StringBuilder builder = new StringBuilder();
        for (GraphRetrievalResult.MatchedEntity entity : entities) {
            builder.append("- ").append(entity.name())
                    .append("（").append(entity.type()).append("）");
            if (StringUtils.hasText(entity.description())) {
                builder.append("：").append(entity.description());
            }
            builder.append("\n");
        }
        return builder.toString().trim();
    }

    private String buildRelationContext(List<GraphRetrievalResult.GraphPath> paths) {
        StringBuilder builder = new StringBuilder();
        Set<String> seen = new LinkedHashSet<>();
        for (GraphRetrievalResult.GraphPath path : paths) {
            String line = "- " + path.headName() + " —" + path.relation() + "→ " + path.tailName();
            if (seen.add(line)) {
                builder.append(line).append("\n");
            }
        }
        return builder.toString().trim();
    }

    private String buildChunkContext(List<GraphHit> graphHits) {
        StringBuilder builder = new StringBuilder();
        int index = 1;
        for (GraphHit hit : graphHits) {
            if (index > CONTEXT_CHUNK_LIMIT) {
                break;
            }
            String text = hit.text() == null ? "" : hit.text().replaceAll("\\s+", " ").trim();
            if (text.length() > CONTEXT_CHUNK_MAX_LENGTH) {
                text = text.substring(0, CONTEXT_CHUNK_MAX_LENGTH) + "...";
            }
            builder.append("[片段").append(index++).append("] ").append(text).append("\n");
        }
        return builder.toString().trim();
    }

    // ==================== 引用组装 ====================

    /** 按文档去重构建引用列表，保留评分最高的切片，文件名从关系库补充 */
    private List<AskQuestionResponse.Citation> buildCitations(List<GraphHit> graphHits) {
        Map<Long, AskQuestionResponse.Citation> citationsByDocument = new LinkedHashMap<>();
        Map<Long, String> fileNameById = resolveFileNames(graphHits);

        for (GraphHit hit : graphHits) {
            if (hit.documentId() == null) {
                continue;
            }
            AskQuestionResponse.Citation existing = citationsByDocument.get(hit.documentId());
            if (existing != null && existing.score() >= hit.score()) {
                continue;
            }
            String fileName = fileNameById.getOrDefault(hit.documentId(), "未知文档");
            citationsByDocument.put(hit.documentId(), new AskQuestionResponse.Citation(
                    hit.documentId(),
                    hit.chunkId(),
                    hit.chunkIndex(),
                    fileName,
                    hit.score(),
                    null,
                    "GRAPH",
                    hit.mentionedEntities()));
        }
        return List.copyOf(citationsByDocument.values());
    }

    private Map<Long, String> resolveFileNames(List<GraphHit> graphHits) {
        Set<Long> documentIds = new LinkedHashSet<>();
        for (GraphHit hit : graphHits) {
            if (hit.documentId() != null) {
                documentIds.add(hit.documentId());
            }
        }
        if (documentIds.isEmpty()) {
            return Map.of();
        }
        try {
            List<DocumentEntity> documents = documentMapper.selectList(
                    new LambdaQueryWrapper<DocumentEntity>()
                            .select(DocumentEntity::getId, DocumentEntity::getFileName)
                            .in(DocumentEntity::getId, documentIds));
            Map<Long, String> fileNameById = new LinkedHashMap<>();
            for (DocumentEntity document : documents) {
                fileNameById.put(document.getId(), document.getFileName());
            }
            return fileNameById;
        } catch (Exception e) {
            log.warn("解析引用文件名失败: error={}", e.getMessage());
            return Map.of();
        }
    }

    // ==================== 可视化组装 ====================

    private GraphVisualizationVO buildVisualization(GraphRetrievalResult result) {
        Map<String, GraphVisualizationVO.Node> nodeMap = new LinkedHashMap<>();
        List<GraphVisualizationVO.Edge> edges = new ArrayList<>();

        for (GraphRetrievalResult.MatchedEntity entity : result.matchedEntities()) {
            nodeMap.putIfAbsent(entity.name(), new GraphVisualizationVO.Node(
                    entity.name(), entity.name(), entity.type(), "matched",
                    entity.description(), entity.mentionCount(), entity.score()));
        }

        int edgeCount = 0;
        for (GraphRetrievalResult.GraphPath path : result.paths()) {
            if (edgeCount >= VISUALIZATION_PATH_LIMIT) {
                break;
            }
            nodeMap.putIfAbsent(path.headName(), new GraphVisualizationVO.Node(
                    path.headName(), path.headName(), path.headType(), "related",
                    "", 0, path.confidence()));
            nodeMap.putIfAbsent(path.tailName(), new GraphVisualizationVO.Node(
                    path.tailName(), path.tailName(), path.tailType(), "related",
                    "", 0, path.confidence()));
            edges.add(new GraphVisualizationVO.Edge(
                    path.headName(), path.tailName(), path.relation(), path.confidence()));
            edgeCount++;
        }

        return new GraphVisualizationVO(
                List.copyOf(nodeMap.values()),
                GraphVisualizationVO.deduplicateEdges(edges),
                result.durationMs());
    }
}
