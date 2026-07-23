package org.dromara.rag.neo4j.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Neo4j 图谱 Schema 初始化器。
 * <p>
 * 应用启动后自动创建图谱所需的约束和索引：
 * <ul>
 * <li>Chunk / Document 节点唯一约束</li>
 * <li>Entity 节点 (name, type, groupId) 组合唯一约束（与写入侧 MERGE 键一致）</li>
 * <li>实体名称全文索引 {@code entity_name_index}（图谱召回答体匹配依赖此索引）</li>
 * </ul>
 * <p>
 * 在虚拟线程中异步执行，避免 Neo4j 不可用时阻塞应用启动；
 * 单条语句失败仅记录警告，不影响其他语句和应用启动。
 * 仅在 {@code graphrag.neo4j.enabled=true} 时生效。
 * </p>
 *
 * @author Diting-RAG Team
 */
@Component
@Slf4j
@ConditionalOnProperty(name = "graphrag.neo4j.enabled", havingValue = "true")
public class Neo4jSchemaInitializer implements ApplicationRunner {

    /** Schema 初始化语句列表（约束 + 全文索引） */
    private static final List<String> SCHEMA_STATEMENTS = List.of(
            "CREATE CONSTRAINT chunk_unique IF NOT EXISTS FOR (c:Chunk) REQUIRE c.id IS UNIQUE",
            "CREATE CONSTRAINT document_unique IF NOT EXISTS FOR (d:Document) REQUIRE d.id IS UNIQUE",
            "CREATE CONSTRAINT entity_unique IF NOT EXISTS FOR (e:Entity) REQUIRE (e.name, e.type, e.groupId) IS UNIQUE",
            "CREATE FULLTEXT INDEX entity_name_index IF NOT EXISTS FOR (e:Entity) ON EACH [e.name, e.description]"
    );

    private final Neo4jClient neo4jClient;

    public Neo4jSchemaInitializer(Neo4jClient neo4jClient) {
        this.neo4jClient = neo4jClient;
    }

    @Override
    public void run(ApplicationArguments args) {
        // 虚拟线程异步初始化：Neo4j 不可用时连接获取超时较长，不应阻塞应用启动
        Thread.startVirtualThread(this::initializeSchema);
    }

    /**
     * 逐条执行 Schema 语句，失败隔离（单条失败不影响后续语句）。
     */
    private void initializeSchema() {
        int successCount = 0;
        for (String statement : SCHEMA_STATEMENTS) {
            try {
                neo4jClient.query(statement).run();
                successCount++;
            } catch (Exception e) {
                log.warn("Neo4j Schema 语句执行失败: [{}], reason={}", statement, e.getMessage());
            }
        }
        if (successCount == SCHEMA_STATEMENTS.size()) {
            log.info("Neo4j 图谱 Schema 初始化完成: {}/{} 条语句执行成功", successCount, SCHEMA_STATEMENTS.size());
        } else {
            log.warn("Neo4j 图谱 Schema 初始化不完整: {}/{} 条语句执行成功，图谱召回可能受影响（可手动在 Neo4j Browser 中补建）",
                    successCount, SCHEMA_STATEMENTS.size());
        }
    }
}
