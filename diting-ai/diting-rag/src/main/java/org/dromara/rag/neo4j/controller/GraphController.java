package org.dromara.rag.neo4j.controller;

import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.R;
import org.dromara.rag.group.service.GroupMembershipService;
import org.dromara.rag.neo4j.chat.GraphChatService;
import org.dromara.rag.neo4j.model.vo.EntityDetailVO;
import org.dromara.rag.neo4j.model.vo.EntityPageVO;
import org.dromara.rag.neo4j.model.vo.GraphChatVO;
import org.dromara.rag.neo4j.model.vo.GraphStatisticsVO;
import org.dromara.rag.neo4j.model.vo.GraphVisualizationVO;
import org.dromara.rag.neo4j.service.GraphQueryService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 知识图谱查询与问答 Controller。
 * <p>
 * 为知识图谱前端模块提供接口：全图总览、问答检索、实体子图、实体检索、
 * 实体详情、类型清单、图谱统计和图谱问答。
 * 仅在 {@code graphrag.neo4j.enabled=true} 时注册。
 * </p>
 *
 * @author Diting-RAG Team
 */
@RestController
@RequestMapping("/rag/graph")
@Slf4j
@ConditionalOnProperty(name = "graphrag.neo4j.enabled", havingValue = "true")
public class GraphController {

    private final GraphQueryService graphQueryService;
    private final GraphChatService graphChatService;
    private final GroupMembershipService groupMembershipService;

    public GraphController(GraphQueryService graphQueryService,
                           GraphChatService graphChatService,
                           GroupMembershipService groupMembershipService) {
        this.graphQueryService = graphQueryService;
        this.graphChatService = graphChatService;
        this.groupMembershipService = groupMembershipService;
    }

    /**
     * 全图采样总览（探索页首屏）。
     */
    @GetMapping("/overview")
    public R<GraphVisualizationVO> overview(@RequestParam Long groupId,
                                            @RequestParam(defaultValue = "150") int limit) {
        groupMembershipService.requireGroupReadable(groupId);
        return R.ok(graphQueryService.overview(groupId, limit));
    }

    /**
     * 问题驱动的图谱检索（返回可视化节点与边）。
     */
    @GetMapping("/search")
    public R<GraphVisualizationVO> search(@RequestParam Long groupId,
                                          @RequestParam String question) {
        groupMembershipService.requireGroupReadable(groupId);
        var result = graphChatService.retrieveVisualization(groupId, question);
        return R.ok(result);
    }

    /**
     * 实体中心子图（探索页节点扩展 / 证据溯源弹窗）。
     */
    @GetMapping("/subgraph")
    public R<GraphVisualizationVO> subgraph(@RequestParam Long groupId,
                                            @RequestParam String entityName,
                                            @RequestParam(defaultValue = "1") int depth) {
        groupMembershipService.requireGroupReadable(groupId);
        return R.ok(graphQueryService.subgraph(groupId, entityName, depth));
    }

    /**
     * 实体分页检索。
     */
    @GetMapping("/entities")
    public R<EntityPageVO> entities(@RequestParam Long groupId,
                                    @RequestParam(required = false) String keyword,
                                    @RequestParam(required = false) String type,
                                    @RequestParam(defaultValue = "1") int page,
                                    @RequestParam(defaultValue = "20") int pageSize) {
        groupMembershipService.requireGroupReadable(groupId);
        return R.ok(graphQueryService.entities(groupId, keyword, type, page, pageSize));
    }

    /**
     * 实体详情（属性 + 关系 + 提及切片）。
     */
    @GetMapping("/entity")
    public R<EntityDetailVO> entityDetail(@RequestParam Long groupId,
                                          @RequestParam String name) {
        groupMembershipService.requireGroupReadable(groupId);
        EntityDetailVO detail = graphQueryService.entityDetail(groupId, name);
        return detail == null ? R.fail("实体不存在") : R.ok(detail);
    }

    /**
     * 实体类型清单（前端筛选器）。
     */
    @GetMapping("/types")
    public R<List<String>> types(@RequestParam Long groupId) {
        groupMembershipService.requireGroupReadable(groupId);
        return R.ok(graphQueryService.types(groupId));
    }

    /**
     * 图谱统计看板。
     */
    @GetMapping("/statistics")
    public R<GraphStatisticsVO> statistics(@RequestParam Long groupId) {
        groupMembershipService.requireGroupReadable(groupId);
        return R.ok(graphQueryService.statistics(groupId));
    }

    /**
     * 图谱问答（仅图谱通道检索 + LLM 生成）。
     */
    @PostMapping("/chat")
    public R<GraphChatVO> chat(@RequestBody GraphChatRequest request) {
        if (request.groupId() == null || request.question() == null || request.question().isBlank()) {
            return R.fail("groupId 与 question 不能为空");
        }
        groupMembershipService.requireGroupReadable(request.groupId());
        return R.ok(graphChatService.chat(request.groupId(), request.question().trim()));
    }

    /**
     * 图谱问答请求体。
     *
     * @param groupId  群组 ID
     * @param question 用户问题
     */
    public record GraphChatRequest(Long groupId, String question) {
    }
}
