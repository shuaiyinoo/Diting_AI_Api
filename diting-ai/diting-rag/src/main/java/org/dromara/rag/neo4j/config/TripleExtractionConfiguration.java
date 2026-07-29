package org.dromara.rag.neo4j.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

/**
 * 三元组抽取专用 Ollama LLM 配置。
 * <p>
 * 全局 {@code spring.ai.model.chat=openai}，Spring AI 默认只会注册 {@code openAiChatModel} 这一个
 * {@link ChatModel} Bean，并据此构建默认 {@code ChatClient.Builder}。若再注册一个 {@link OllamaChatModel}
 * 类型的 Bean，会与 openAiChatModel 形成两个 ChatModel，导致默认 ChatClient.Builder 装配失败。
 * 因此这里把 OllamaChatModel 放在内部 {@link Configuration} 里构建（不作为顶层 Bean 暴露），
 * 仅通过带 {@link Qualifier} 的工厂方法以 {@link ChatModel} 形式提供给三元组抽取服务，
 * 与问答/查询规划使用的 OpenAI（DeepSeek）链路完全隔离、各自显式调用。
 * </p>
 *
 * @author Diting-RAG Team
 */
@Configuration
public class TripleExtractionConfiguration {

    /** 三元组抽取服务按类型 + 限定符注入此 Bean，不会干扰默认的 openAiChatModel */
    public static final String TRIPLE_EXTRACTION_MODEL = "tripleExtractionOllamaChatModel";

    /**
     * 显式指定默认 {@link ChatClient.Builder} 使用 {@code openAiChatModel}。
     * <p>
     * 容器内存在多个 {@link ChatModel}（openAiChatModel + 本地 Ollama）时，
     * Spring AI 自动配置的 {@code chatClientBuilder} 无法唯一确定 ChatModel 而装配失败。
     * 自动配置方法标注 {@code @ConditionalOnMissingBean}，此处显式提供后其不再创建，
     * 由本方法绑定 openAiChatModel，保持问答/查询规划等默认链路行为不变。
     * </p>
     */
    @Bean
    public ChatClient.Builder chatClientBuilder(@Qualifier("openAiChatModel") ChatModel openAiChatModel) {
        return ChatClient.builder(openAiChatModel);
    }

    @Configuration
    static class OllamaModelConfig {

        @Bean(TRIPLE_EXTRACTION_MODEL)
        @Qualifier(TRIPLE_EXTRACTION_MODEL)
        public ChatModel tripleExtractionOllamaChatModel(
                @Value("${spring.ai.ollama.base-url:http://localhost:11434}") String baseUrl,
                @Value("${spring.ai.ollama.chat.model:qwen3:4b-instruct-2507-q4_K_M}") String model,
                @Value("${graphrag.neo4j.extraction.call-timeout-seconds:300}") long callTimeoutSeconds,
                @Value("${spring.ai.ollama.request-timeout-seconds:300}") long timeoutSeconds) {
            // 本地 qwen3 推理较慢，必须给 Ollama HTTP 客户端设置大超时（默认仅 10s 会直接报
            // "Total timeout 10000 ms elapsed"）。HTTP 超时需 >= 单次 LLM 调用超时，确保一次抽取能完整返回。
            Duration httpTimeout = Duration.ofSeconds(Math.max(timeoutSeconds, callTimeoutSeconds));

            // 通过 JdkClientHttpRequestFactory 设置读取超时，连接超时通过 HttpClient 设置
            HttpClient httpClient = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();
            JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
            factory.setReadTimeout(httpTimeout);

            // 构建带自定义超时的 RestClient.Builder，通过 OllamaApi builder 传入
            RestClient.Builder restClientBuilder = RestClient.builder()
                    .baseUrl(baseUrl)
                    .requestFactory(factory);
            OllamaApi ollamaApi = OllamaApi.builder()
                    .baseUrl(baseUrl)
                    .restClientBuilder(restClientBuilder)
                    .build();

            OllamaChatOptions options = OllamaChatOptions.builder()
                    .model(model)
                    .disableThinking()
                    .build();
            return OllamaChatModel.builder()
                    .ollamaApi(ollamaApi)
                    .options(options)
                    .build();
        }
    }
}
