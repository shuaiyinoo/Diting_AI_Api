package org.dromara.rag.assistant.agent;

import org.dromara.rag.assistant.memory.AssistantShortTermMemoryHook;
import org.dromara.rag.assistant.model.enums.AssistantToolMode;
import org.dromara.rag.assistant.model.vo.chat.AssistantAgentResult;
import org.dromara.rag.assistant.support.config.AssistantPromptContextBuilder;
import org.dromara.common.core.exception.ServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 助手 Agent 门面服务（Spring AI 2.x 版本）。
 * <p>封装 ChatClient 的调用逻辑，提供同步聊天和流式聊天的统一入口。</p>
 * <p>负责构建系统提示词、组装上下文消息、注册知识库检索工具，
 * 并在调用失败时转换为业务异常抛出。</p>
 */
@Component
public class AssistantAgentFacade {

    private static final Logger log = LoggerFactory.getLogger(AssistantAgentFacade.class);

    private final ChatClient.Builder chatClientBuilder;
    private final AssistantShortTermMemoryHook shortTermMemoryHook;
    private final AssistantPromptContextBuilder promptContextBuilder;
    private final AssistantKnowledgeBaseTool knowledgeBaseTool;

    public AssistantAgentFacade(
            ChatClient.Builder chatClientBuilder,
            AssistantShortTermMemoryHook shortTermMemoryHook,
            AssistantPromptContextBuilder promptContextBuilder,
            AssistantKnowledgeBaseTool knowledgeBaseTool
    ) {
        this.chatClientBuilder = chatClientBuilder;
        this.shortTermMemoryHook = shortTermMemoryHook;
        this.promptContextBuilder = promptContextBuilder;
        this.knowledgeBaseTool = knowledgeBaseTool;
    }

    /**
     * 同步聊天。
     */
    public AssistantAgentResult chat(
            Long userId,
            Long sessionId,
            AssistantToolMode toolMode,
            Long groupId,
            String userMessage
    ) {
        String instruction = promptContextBuilder.buildChatInstruction(userId, sessionId, toolMode, groupId);
        AssistantKnowledgeBaseToolResultHolder resultHolder = new AssistantKnowledgeBaseToolResultHolder();
        List<Message> contextMessages = shortTermMemoryHook.assembleBeforeModelMessages(
                userId, sessionId, toolMode, groupId, userMessage
        );

        ChatClient chatClient = chatClientBuilder.build();
        String reply;
        try {
            if (toolMode == AssistantToolMode.KB_SEARCH) {
                reply = chatClient.prompt()
                        .system(instruction)
                        .messages(contextMessages)
                        .toolContext(Map.of(
                                AssistantKnowledgeBaseTool.GROUP_ID_CONTEXT_KEY, groupId,
                                AssistantKnowledgeBaseTool.RESULT_HOLDER_CONTEXT_KEY, resultHolder
                        ))
                        .tools(knowledgeBaseTool)
                        .call()
                        .content();
            } else {
                reply = chatClient.prompt()
                        .system(instruction)
                        .messages(contextMessages)
                        .call()
                        .content();
            }
        } catch (RuntimeException exception) {
            throw new ServiceException("助手调用失败", exception);
        }

        if (log.isDebugEnabled()) {
            log.debug(
                    "AssistantAgentFacade.chat result. userId={}, sessionId={}, toolMode={}, groupId={}, reply={}",
                    userId, sessionId, toolMode, groupId, abbreviate(reply)
            );
        }
        if (reply == null || reply.isBlank()) {
            throw new ServiceException("助手返回内容为空");
        }
        return new AssistantAgentResult(reply, resultHolder.currentCitations());
    }

    /**
     * 流式聊天。
     */
    public AssistantAgentResult streamChat(
            Long userId,
            Long sessionId,
            AssistantToolMode toolMode,
            Long groupId,
            String userMessage,
            Consumer<String> deltaConsumer
    ) {
        String instruction = promptContextBuilder.buildChatInstruction(userId, sessionId, toolMode, groupId);
        AssistantKnowledgeBaseToolResultHolder resultHolder = new AssistantKnowledgeBaseToolResultHolder();
        List<Message> contextMessages = shortTermMemoryHook.assembleBeforeModelMessages(
                userId, sessionId, toolMode, groupId, userMessage
        );

        ChatClient chatClient = chatClientBuilder.build();
        StringBuilder finalReply = new StringBuilder();
        try {
            if (toolMode == AssistantToolMode.KB_SEARCH) {
                chatClient.prompt()
                        .system(instruction)
                        .messages(contextMessages)
                        .toolContext(Map.of(
                                AssistantKnowledgeBaseTool.GROUP_ID_CONTEXT_KEY, groupId,
                                AssistantKnowledgeBaseTool.RESULT_HOLDER_CONTEXT_KEY, resultHolder
                        ))
                        .tools(knowledgeBaseTool)
                        .stream()
                        .content()
                        .doOnNext(chunk -> {
                            if (chunk != null && !chunk.isBlank()) {
                                finalReply.append(chunk);
                                deltaConsumer.accept(chunk);
                            }
                        })
                        .blockLast();
            } else {
                chatClient.prompt()
                        .system(instruction)
                        .messages(contextMessages)
                        .stream()
                        .content()
                        .doOnNext(chunk -> {
                            if (chunk != null && !chunk.isBlank()) {
                                finalReply.append(chunk);
                                deltaConsumer.accept(chunk);
                            }
                        })
                        .blockLast();
            }
        } catch (RuntimeException exception) {
            throw new ServiceException("助手调用失败", exception);
        }

        String reply = finalReply.toString().trim();
        if (log.isDebugEnabled()) {
            log.debug(
                    "AssistantAgentFacade.streamChat result. userId={}, sessionId={}, toolMode={}, groupId={}, reply={}, citationCount={}",
                    userId, sessionId, toolMode, groupId, abbreviate(reply), resultHolder.currentCitations().size()
            );
        }
        if (reply.isBlank()) {
            throw new ServiceException("助手返回内容为空");
        }
        return new AssistantAgentResult(reply, resultHolder.currentCitations());
    }

    private String abbreviate(String text) {
        if (text == null) {
            return null;
        }
        String normalized = text.replace("\r\n", "\n").replace('\n', ' ').trim();
        if (normalized.length() > 200) {
            return normalized.substring(0, 200) + "...";
        }
        return normalized;
    }
}
