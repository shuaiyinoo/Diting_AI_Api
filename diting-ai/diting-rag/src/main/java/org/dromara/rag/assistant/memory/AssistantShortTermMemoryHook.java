package org.dromara.rag.assistant.memory;

import org.dromara.rag.assistant.model.enums.AssistantMessageRole;
import org.dromara.rag.assistant.model.enums.AssistantToolMode;
import org.dromara.rag.assistant.model.vo.message.AssistantMessageVO;
import org.dromara.rag.assistant.service.AssistantConversationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.*;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 助手上下文组装器（原 AssistantShortTermMemoryHook）。
 * <p>负责在每次模型调用前从数据库加载会话上下文（紧凑摘要、会话记忆、最近消息），
 * 构建发送给 LLM 的消息列表，实现短期记忆的自动注入。</p>
 * <p>Spring AI 2.x 版本：不再依赖 Alibaba Agent 的 Hook 体系，
 * 由 {@link org.dromara.rag.assistant.agent.AssistantAgentFacade} 直接调用此服务组装上下文。</p>
 */
@Component
public class AssistantShortTermMemoryHook {

    private static final Logger log = LoggerFactory.getLogger(AssistantShortTermMemoryHook.class);
    private static final int RECENT_MESSAGE_LIMIT = 10;
    private static final int RUNTIME_TOKEN_THRESHOLD = 50000;

    private final AssistantConversationService assistantConversationService;

    public AssistantShortTermMemoryHook(AssistantConversationService assistantConversationService) {
        this.assistantConversationService = assistantConversationService;
    }

    /**
     * 组装模型调用前的消息列表（无运行时消息的便捷方法）。
     */
    public List<Message> assembleBeforeModelMessages(
            Long userId,
            Long sessionId,
            AssistantToolMode toolMode,
            Long groupId,
            String currentQuestion
    ) {
        return assembleBeforeModelMessages(userId, sessionId, toolMode, groupId, currentQuestion, List.of());
    }

    /**
     * 组装模型调用前的消息列表（完整参数版本）。
     * <p>按以下顺序构建发送给 LLM 的消息列表：</p>
     * <ol>
     *   <li>紧凑摘要（作为系统消息注入）</li>
     *   <li>会话记忆（作为系统消息注入）</li>
     *   <li>最近的对话历史</li>
     *   <li>运行时工具消息</li>
     *   <li>当前用户问题</li>
     * </ol>
     */
    public List<Message> assembleBeforeModelMessages(
            Long userId,
            Long sessionId,
            AssistantToolMode toolMode,
            Long groupId,
            String currentQuestion,
            List<Message> runtimeMessages
    ) {
        List<Message> messages = new ArrayList<>();
        AssistantConversationService.AssistantConversationContext conversationContext =
                assistantConversationService.loadConversationContext(userId, sessionId, RECENT_MESSAGE_LIMIT);
        addSystemMemory(messages, "compact summary", conversationContext.compactSummary());
        addSystemMemory(messages, "session memory", conversationContext.sessionMemory());
        appendRecentMessages(messages, conversationContext.recentMessages(), currentQuestion);
        appendRuntimeToolMessages(messages, runtimeMessages);
        messages.add(new UserMessage(currentQuestion));
        return messages;
    }

    public boolean shouldRuntimeCompact(int estimatedTokens) {
        return estimatedTokens > RUNTIME_TOKEN_THRESHOLD;
    }

    public List<Message> runtimeCompact(List<Message> messages) {
        if (messages == null || messages.isEmpty()) {
            return List.of();
        }
        int keepCount = Math.min(3, messages.size());
        return new ArrayList<>(messages.subList(messages.size() - keepCount, messages.size()));
    }

    private void addSystemMemory(List<Message> messages, String label, String content) {
        if (content == null || content.isBlank()) {
            return;
        }
        messages.add(new SystemMessage((label + System.lineSeparator() + content).trim()));
    }

    private void appendRecentMessages(
            List<Message> messages,
            List<AssistantMessageVO> recentMessages,
            String currentQuestion
    ) {
        if (recentMessages == null || recentMessages.isEmpty()) {
            return;
        }
        int lastIndex = recentMessages.size() - 1;
        for (int index = 0; index < recentMessages.size(); index++) {
            AssistantMessageVO recentMessage = recentMessages.get(index);
            if (recentMessage == null || recentMessage.content() == null || recentMessage.content().isBlank()) {
                continue;
            }
            boolean isCurrentQuestionEcho = index == lastIndex
                    && recentMessage.role() == AssistantMessageRole.USER
                    && currentQuestion.equals(recentMessage.content().trim());
            if (isCurrentQuestionEcho) {
                continue;
            }
            switch (recentMessage.role()) {
                case USER -> messages.add(new UserMessage(formatRecentMessage(recentMessage)));
                case ASSISTANT -> messages.add(new AssistantMessage(formatRecentMessage(recentMessage)));
                case TOOL -> messages.add(new AssistantMessage(formatToolMessage(recentMessage.content())));
            }
        }
    }

    private void appendRuntimeToolMessages(List<Message> messages, List<Message> runtimeMessages) {
        if (runtimeMessages == null || runtimeMessages.isEmpty()) {
            return;
        }
        for (Message runtimeMessage : runtimeMessages) {
            if (!(runtimeMessage instanceof ToolResponseMessage toolResponseMessage)) {
                continue;
            }
            if (toolResponseMessage.getResponses() == null || toolResponseMessage.getResponses().isEmpty()) {
                continue;
            }
            for (ToolResponseMessage.ToolResponse response : toolResponseMessage.getResponses()) {
                if (response == null || response.responseData() == null || response.responseData().isBlank()) {
                    continue;
                }
                messages.add(new AssistantMessage(formatToolMessage(response.responseData())));
            }
        }
    }

    private String formatRecentMessage(AssistantMessageVO message) {
        String mode = message.toolMode() == null ? "UNKNOWN" : message.toolMode().name();
        return ("[历史消息 | 模式：" + mode + "]" + System.lineSeparator() + message.content()).trim();
    }

    private String formatToolMessage(String content) {
        return ("[工具观察]" + System.lineSeparator() + content).trim();
    }
}
