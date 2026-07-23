package org.dromara.rag.neo4j.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.neo4j.repository.config.EnableNeo4jRepositories;

/**
 * Neo4j 配置类。
 * <p>
 * 启用 Neo4j Repository 扫描（显式指定 basePackages，避免扫描到 MyBatis Mapper）。
 * 连接参数（uri、认证、连接池）由 Spring Boot 自动配置从 application.yml 的
 * spring.neo4j.* 命名空间读取，无需在此重复声明。
 * </p>
 *
 * @author Diting-RAG Team
 */
@Configuration
@EnableNeo4jRepositories(basePackages = "org.dromara.rag.neo4j.repository")
public class Neo4jConfig {
}
