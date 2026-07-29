package org.dromara.rag.neo4j.config;

import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

/**
 * Neo4j 知识图谱相关提示词配置。
 * <p>
 * 所有提示词模板均从 {@code prompts/neo4j/*.st} 加载（与 qa / query-planning 模块保持一致），
 * 使用 Spring AI 的 {@link PromptTemplate}（StringTemplate 语法），支持 {@code {变量}} 插值，
 * 字面量花括号需转义为 {@code \{} / {@code \}}。
 * </p>
 *
 * @author Diting-RAG Team
 */
@Configuration
public class Neo4jPromptConfiguration {

    /** 三元组抽取系统提示词：定义 LLM 角色与抽取规则（无变量） */
    @Bean("tripleExtractionSystemPromptTemplate")
    public PromptTemplate tripleExtractionSystemPromptTemplate() {
        return PromptTemplate.builder()
                .resource(new ClassPathResource("prompts/neo4j/triple-extraction-system.st"))
                .build();
    }

    /** 三元组抽取用户提示词：含 few-shot 示例，支持 {sourceDoc}/{chunkIndex}/{chunkText} 插值 */
    @Bean("tripleExtractionUserPromptTemplate")
    public PromptTemplate tripleExtractionUserPromptTemplate() {
        return PromptTemplate.builder()
                .resource(new ClassPathResource("prompts/neo4j/triple-extraction-user.st"))
                .build();
    }

    /** 查询实体抽取提示词：支持 {question} 插值 */
    @Bean("queryEntityExtractionPromptTemplate")
    public PromptTemplate queryEntityExtractionPromptTemplate() {
        return PromptTemplate.builder()
                .resource(new ClassPathResource("prompts/neo4j/query-entity-extraction.st"))
                .build();
    }

    /** 图谱问答系统提示词：定义基于图谱上下文作答的角色与规则（无变量） */
    @Bean("graphChatSystemPromptTemplate")
    public PromptTemplate graphChatSystemPromptTemplate() {
        return PromptTemplate.builder()
                .resource(new ClassPathResource("prompts/neo4j/graph-chat-system.st"))
                .build();
    }

    /** 图谱问答用户提示词：支持 {question}/{entityContext}/{relationContext}/{chunkContext} 插值 */
    @Bean("graphChatUserPromptTemplate")
    public PromptTemplate graphChatUserPromptTemplate() {
        return PromptTemplate.builder()
                .resource(new ClassPathResource("prompts/neo4j/graph-chat-user.st"))
                .build();
    }
}
