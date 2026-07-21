package org.dromara.rag.engine.storage;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/**
 * 对象存储配置类，负责根据配置条件注册合适的 {@link ObjectStorageService} 实现。
 * <p>
 * 注册优先级：
 * <ol>
 *   <li>当 {@code storage.minio.endpoint}、{@code storage.minio.access-key}、
 *       {@code storage.minio.secret-key} 三项全部配置时，注册 {@link MinioStorageService}</li>
 *   <li>否则注册 {@link MissingObjectStorageService} 作为降级占位实现</li>
 * </ol>
 * <p>
 * 使用 {@code @Configuration + @Bean} 而非 {@code @Service + @ConditionalOnMissingBean}，
 * 确保 Spring 按声明顺序求值条件，避免组件扫描时条件求值顺序不确定导致 Bean 缺失。
 *
 * @author Argus-RAG Team
 */
@Configuration
public class StorageConfiguration {

    /**
     * 注册 MinIO 存储实现（生产环境）。
     * <p>
     * 仅当三项必需配置全部存在时才注册。
     *
     * @param environment Spring 环境对象
     * @return MinIO 存储服务实例
     */
    @Bean
    @ConditionalOnProperty(prefix = "storage.minio", name = {"endpoint", "access-key", "secret-key"})
    public ObjectStorageService minioStorageService(Environment environment) {
        return new MinioStorageService(environment);
    }

    /**
     * 注册降级占位存储实现（未配置 MinIO 时）。
     * <p>
     * 仅当容器中不存在任何 {@link ObjectStorageService} 时才注册，
     * 确保应用在缺少存储配置时仍可正常启动。
     *
     * @param environment Spring 环境对象
     * @return 降级存储服务实例
     */
    @Bean
    @ConditionalOnMissingBean(ObjectStorageService.class)
    public ObjectStorageService missingObjectStorageService(Environment environment) {
        return new MissingObjectStorageService(environment);
    }
}
