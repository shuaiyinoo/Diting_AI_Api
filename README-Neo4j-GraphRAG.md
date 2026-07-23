# Neo4j 知识图谱增强 RAG 系统集成报告

> **技术栈**：Spring Boot 4.0/4.1 + Spring AI 2.0 GA + Spring Framework 7.0 + Java 21+ + Neo4j 5.x
>
> **适用场景**：在已有向量召回 + 关键词召回的 RAG 基础上，引入 Neo4j 知识图谱弥补"文档间关系"不足的问题，实现向量 + 关键词 + 图谱三路混合召回。

---

## 目录

- [1. 整体架构设计](#1-整体架构设计)
- [2. Neo4j 数据库安装与初始化](#2-neo4j-数据库安装与初始化)
- [3. 项目依赖与基础配置](#3-项目依赖与基础配置)
- [4. 文档解析与分块策略](#4-文档解析与分块策略)
- [5. 三元组抽取](#5-三元组抽取)
- [6. 三元数据的存储](#6-三元数据的存储)
- [7. 三元数据的召回（图谱检索）](#7-三元数据的召回图谱检索)
- [8. 三路混合检索融合](#8-三路混合检索融合)
- [9. 前端知识图谱可视化](#9-前端知识图谱可视化)
- [10. 完整流程串联与最佳实践](#10-完整流程串联与最佳实践)
- [附录 A：Cypher 速查表](#附录-acypher-速查表)
- [附录 B：常见问题排查](#附录-b常见问题排查)

---

## 1. 整体架构设计

### 1.1 为什么需要引入知识图谱

传统 RAG 的三种召回方式各有局限：

| 召回方式 | 擅长 | 局限 |
|---------|------|------|
| **向量召回** | 语义相似、模糊意图匹配 | 无法理解实体间关联关系，多跳推理能力弱 |
| **关键词召回** | 精确术语匹配 | 同义词/近义词覆盖差，无关系推理 |
| **图谱召回（新增）** | 实体关系推理、多跳查询、关联知识发现 | 依赖三元组抽取质量，构建成本较高 |

**典型问题举例**：

```
用户提问："Spring Boot 的作者还创建了哪些项目？"

❌ 向量召回：只能找到语义相似的 Spring Boot 文档片段
❌ 关键词召回：只能匹配包含 "Spring Boot" 的文档
✅ 图谱召回：Rod Johnson → 创建了 → Spring Framework → 关联 → 其他项目
```

### 1.2 系统架构图

```
┌─────────────────────────────────────────────────────────────────────┐
│                          前端层 (Frontend)                           │
│  ┌─────────────┐  ┌──────────────┐  ┌────────────────────────────┐ │
│  │  对话界面    │  │ 知识图谱可视化 │  │  检索结果展示（来源追溯）    │ │
│  │  (Chat UI)  │  │  (ECharts/G6) │  │  (Source Tracing)         │ │
│  └──────┬──────┘  └──────┬───────┘  └────────────┬───────────────┘ │
└─────────┼────────────────┼───────────────────────┼─────────────────┘
          │                │                       │
┌─────────┼────────────────┼───────────────────────┼─────────────────┐
│         ▼                ▼                       ▼   API 层         │
│  ┌──────────────────────────────────────────────────────────────┐  │
│  │              Spring Boot 4.x REST Controller                  │  │
│  │    /chat    /graph/search    /graph/visualize    /ingest     │  │
│  └──────────────────────────┬───────────────────────────────────┘  │
└─────────────────────────────┼──────────────────────────────────────┘
                              │
┌─────────────────────────────┼──────────────────────────────────────┐
│                        服务层 (Service)                              │
│  ┌─────────────┐  ┌──────────────────┐  ┌────────────────────────┐ │
│  │ 文档摄入服务  │  │  混合检索编排服务   │  │   ChatClient 对话服务   │ │
│  │ IngestSvc   │  │ HybridRetrieval  │  │   (Spring AI 2.0)     │ │
│  └──────┬──────┘  └────────┬─────────┘  └────────────────────────┘ │
│         │                  │                                        │
│  ┌──────┴──────────┐ ┌─────┴──────────────────────────────┐        │
│  │ 三元组抽取 Pipeline│ │  向量召回  │  关键词召回  │  图谱召回  │        │
│  │ (LLM Extract)   │ │ VectorSearch│ KeywordSearch│GraphSearch│       │
│  └──────┬──────────┘ └─────────────┴─────────────┴────┬─────┘       │
└─────────┼──────────────────────────────────────────────┼────────────┘
          │                                              │
┌─────────┼──────────────────────────────────────────────┼────────────┐
│         ▼               存储层 (Storage)                 ▼            │
│  ┌──────────────┐  ┌──────────────┐  ┌─────────────────────────┐   │
│  │  向量数据库    │  │  关键词索引    │  │     Neo4j 图数据库       │   │
│  │ (向量+原文Chunk)│  │ (ES/全文索引) │  │  (Entity + Relation)    │   │
│  └──────────────┘  └──────────────┘  └─────────────────────────┘   │
└────────────────────────────────────────────────────────────────────┘
```

### 1.3 数据流转总览

```
文档摄入阶段（离线）:
  原始文档 → 解析 → 分块 → [向量嵌入 → 向量库]
                           → [三元组抽取 → Neo4j 图谱]
                           → [全文索引 → 关键词库]

查询阶段（在线）:
  用户问题 → [向量召回] ─┐
            → [关键词召回]─┼→ 结果融合排序 → 上下文组装 → LLM 生成答案
            → [图谱召回] ─┘                    → 来源追溯
```

---

## 2. Neo4j 数据库安装与初始化

### 2.1 Docker 安装（推荐）

#### 2.1.1 基础安装

```bash
docker run \
  --name neo4j-graphrag \
  --restart always \
  -p 7474:7474 \
  -p 7687:7687 \
  -e NEO4J_AUTH=neo4j/your_secure_password \
  -e NEO4J_PLUGINS='["apoc","graph-data-science"]' \
  -e NEO4J_dbms_security_procedures_unrestricted=apoc.*,gds.* \
  -e NEO4J_dbms_memory_heap_initial__size=512m \
  -e NEO4J_dbms_memory_heap_max__size=2G \
  -e NEO4J_dbms_memory_pagecache_size=1G \
  -v neo4j_data:/data \
  -v neo4j_logs:/logs \
  -v neo4j_plugins:/plugins \
  neo4j:5.26.0-community
```

**关键参数说明**：

| 参数 | 说明 |
|------|------|
| `-p 7474` | HTTP / Neo4j Browser 端口（Web 管理界面） |
| `-p 7687` | Bolt 协议端口（应用连接端口） |
| `NEO4J_AUTH` | 用户名/密码，首次启动设置 |
| `NEO4J_PLUGINS` | 自动安装 APOC（过程库）和 GDS（图数据科学）插件 |
| `heap_initial/max` | JVM 堆内存，根据机器调整 |
| `pagecache_size` | 页面缓存，影响图查询性能，建议 >= 数据大小 |

#### 2.1.2 docker-compose 方式（推荐生产使用）

创建 `docker-compose.yml`：

```yaml
version: '3.8'

services:
  neo4j:
    image: neo4j:5.26.0-community
    container_name: neo4j-graphrag
    restart: always
    ports:
      - "7474:7474"   # HTTP Browser
      - "7687:7687"   # Bolt
    environment:
      - NEO4J_AUTH=neo4j/your_secure_password
      - NEO4J_PLUGINS=["apoc","graph-data-science"]
      - NEO4J_dbms_security_procedures_unrestricted=apoc.*,gds.*
      - NEO4J_dbms_memory_heap_initial__size=512m
      - NEO4J_dbms_memory_heap_max__size=2G
      - NEO4J_dbms_memory_pagecache_size=1G
      # 向量索引相关配置
      - NEO4J_dbms_security_procedures_allowlist=apoc.*
    volumes:
      - neo4j_data:/data
      - neo4j_logs:/logs
      - neo4j_plugins:/plugins
      - ./neo4j-conf:/conf  # 可选：自定义配置文件
    networks:
      - graphrag-net

volumes:
  neo4j_data:
  neo4j_logs:
  neo4j_plugins:

networks:
  graphrag-net:
    driver: bridge
```

启动：

```bash
docker-compose up -d
docker-compose logs -f neo4j  # 查看启动日志
```

#### 2.1.3 验证安装

```bash
# 浏览器访问
open http://localhost:7474

# 用户名: neo4j
# 密码: your_secure_password
```

在 Neo4j Browser 中执行以下验证：

```cypher
// 1. 检查版本
RETURN db.version();

// 2. 检查 APOC 是否安装
RETURN apoc.version();

// 3. 检查 GDS 是否安装
RETURN gds.version();

// 4. 创建测试数据
CREATE (n:TestNode {name: "hello"}) RETURN n;

// 5. 清理测试数据
MATCH (n:TestNode) DELETE n;
```

### 2.2 Neo4j 向量索引初始化

在 Neo4j Browser 中执行（或通过应用启动时自动执行）：

```cypher
// 创建向量索引（用于 Chunk 节点的向量检索）
// 注意：Neo4j 5.x 使用新的向量索引语法
CREATE VECTOR INDEX chunk_embedding_index IF NOT EXISTS
FOR (c:Chunk) ON (c.embedding)
OPTIONS {
  indexConfig: {
    `vector.dimensions`: 1536,    // 根据你的 Embedding 模型维度调整
    `vector.similarity_function`: 'cosine'
  }
};

// 验证索引创建
SHOW VECTOR INDEXES;
```

### 2.3 图谱 Schema 约束初始化

```cypher
// 实体节点唯一约束（按名称+类型去重）
CREATE CONSTRAINT entity_unique IF NOT EXISTS
FOR (e:Entity) REQUIRE (e.name, e.type) IS UNIQUE;

// Chunk 节点唯一约束
CREATE CONSTRAINT chunk_unique IF NOT EXISTS
FOR (c:Chunk) REQUIRE c.id IS UNIQUE;

// 文档节点唯一约束
CREATE CONSTRAINT document_unique IF NOT EXISTS
FOR (d:Document) REQUIRE d.id IS UNIQUE;

// 为实体名称创建全文索引（用于关键词搜索）
CREATE FULLTEXT INDEX entity_name_index IF NOT EXISTS
FOR (e:Entity) ON EACH [e.name, e.description];

// 验证所有约束
SHOW CONSTRAINTS;
```

---

## 3. 项目依赖与基础配置

### 3.1 Maven 依赖 (pom.xml)

> **重要**：Spring AI 2.0 GA 基于 Spring Boot 4.0/4.1 + Spring Framework 7.0 + Java 21+。
> Jackson 升级到 3.x，配置属性路径移除了 `.options` 段。

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0
         https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>4.0.0</version>
        <relativePath/>
    </parent>

    <groupId>com.example</groupId>
    <artifactId>graphrag-demo</artifactId>
    <version>1.0.0</version>
    <name>GraphRAG Demo</name>

    <properties>
        <java.version>21</java.version>
        <spring-ai.version>2.0.0</spring-ai.version>
    </properties>

    <!-- Spring AI BOM -->
    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>org.springframework.ai</groupId>
                <artifactId>spring-ai-bom</artifactId>
                <version>${spring-ai.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
        </dependencies>
    </dependencyManagement>

    <dependencies>
        <!-- ==================== Spring Boot 核心 ==================== -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>

        <!-- ==================== Spring Data Neo4j（图操作） ==================== -->
        <!-- Spring Boot 4.x 中已更名为 spring-boot-starter-neo4j -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-neo4j</artifactId>
        </dependency>

        <!-- ==================== Spring AI ==================== -->
        <!-- LLM 模型（以 OpenAI 兼容接口为例，也可换 Ollama/DeepSeek） -->
        <dependency>
            <groupId>org.springframework.ai</groupId>
            <artifactId>spring-ai-starter-model-openai</artifactId>
        </dependency>

        <!-- Neo4j 向量存储（用于向量召回，可选——如果你已有独立向量库可不用） -->
        <dependency>
            <groupId>org.springframework.ai</groupId>
            <artifactId>spring-ai-starter-vector-store-neo4j</artifactId>
        </dependency>

        <!-- 向量检索 Advisor（RAG 管道） -->
        <dependency>
            <groupId>org.springframework.ai</groupId>
            <artifactId>spring-ai-advisors-vector-store</artifactId>
        </dependency>

        <!-- ==================== 文档解析 ==================== -->
        <!-- PDF 解析 -->
        <dependency>
            <groupId>org.springframework.ai</groupId>
            <artifactId>spring-ai-pdf-document-reader</artifactId>
        </dependency>

        <!-- Markdown 解析（Spring AI 内置） -->
        <!-- 无需额外依赖，TextReader/MarkdownDocumentReader 已包含在核心中 -->

        <!-- ==================== 工具库 ==================== -->
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <optional>true</optional>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

### 3.2 application.yml 配置

```yaml
spring:
  application:
    name: graphrag-demo

  # ==================== Neo4j 连接配置 ====================
  neo4j:
    uri: bolt://localhost:7687
    authentication:
      username: neo4j
      password: your_secure_password
    # 连接池配置
    pool:
      max-connection-pool-size: 50
      connection-acquisition-timeout: 60s

  # ==================== Spring AI 配置 ====================
  ai:
    # OpenAI 兼容接口（可替换为 DeepSeek/Qwen 等兼容接口）
    openai:
      api-key: ${OPENAI_API_KEY:sk-your-api-key}
      base-url: ${OPENAI_BASE_URL:https://api.openai.com}  # 可替换为代理地址
      chat:
        model: gpt-4o        # 用于三元组抽取和对话生成
        temperature: 0.0     # 三元组抽取用低温度保证稳定性
      embedding:
        model: text-embedding-3-small
        dimensions: 1536

    # Neo4j 向量存储配置
    vectorstore:
      neo4j:
        index-name: chunk_embedding_index  # 必须与 Neo4j 中创建的向量索引名一致
        label: Chunk                        # 存储向量的节点标签
        embedding-property: embedding       # 存储向量的属性名
        embedding-dimension: 1536           # 向量维度
        distance-type: cosine               # 距离函数
        # 检索查询（可选：图遍历扩展）
        retrieval-query: |
          RETURN
            node.id AS id,
            node.text AS text,
            node.metadata AS metadata,
            score,
            [
              (node)-[:MENTIONS]->(e:Entity) |
              {name: e.name, type: e.type, description: e.description}
            ] AS mentionedEntities

# ==================== 应用自定义配置 ====================
graphrag:
  # 文档分块配置
  chunk:
    target-size: 500        # 每块目标 token 数
    overlap-size: 100       # 块间重叠 token 数
    min-size: 100           # 最小块大小（小于此值合并到上一块）

  # 三元组抽取配置
  extraction:
    batch-size: 5           # 每批发送给 LLM 的 chunk 数
    max-retries: 3          # LLM 调用失败重试次数
    model: gpt-4o           # 抽取使用的模型
    temperature: 0.0        # 抽取温度

  # 图谱检索配置
  graph:
    max-depth: 3            # 图遍历最大深度（跳数）
    max-nodes: 50           # 单次查询返回最大节点数
    min-score: 0.5          # 实体匹配最低分数

  # 混合检索权重
  hybrid:
    vector-weight: 0.4      # 向量召回权重
    keyword-weight: 0.3     # 关键词召回权重
    graph-weight: 0.3       # 图谱召回权重
    top-k: 10               # 最终返回的 chunk 数

# ==================== 日志配置 ====================
logging:
  level:
    org.springframework.ai: DEBUG
    org.springframework.data.neo4j: INFO
    com.example.graphrag: DEBUG
```

### 3.3 Spring Boot 启动类

```java
package com.example.graphrag;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync  // 启用异步，用于后台三元组抽取
public class GraphRagApplication {
    public static void main(String[] args) {
        SpringApplication.run(GraphRagApplication.class, args);
    }
}
```

---

## 4. 文档解析与分块策略

### 4.1 核心原则

文档分块是 GraphRAG 的基础，分块质量直接影响：
- **向量召回**：语义完整性
- **三元组抽取**：实体/关系的准确性（块太大→抽取噪音多；块太小→关系断裂）

### 4.2 文档解析器选择

```java
package com.example.graphrag.ingest;

import org.springframework.ai.document.Document;
import org.springframework.ai.document.DocumentReader;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.reader.pdf.config.PdfDocumentReaderConfig;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.reader.markdown.MarkdownDocumentReader;
import org.springframework.ai.reader.markdown.config.MarkdownDocumentReaderConfig;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DocumentParser {

    /**
     * 根据文件类型选择解析器
     */
    public List<Document> parse(Resource resource, String filename) {
        String ext = getFileExtension(filename);

        return switch (ext.toLowerCase()) {
            case "pdf" -> parsePdf(resource);
            case "md"  -> parseMarkdown(resource);
            case "txt", "log" -> parseText(resource);
            default -> throw new IllegalArgumentException(
                "不支持的文件类型: " + ext + "，支持: pdf, md, txt");
        };
    }

    /**
     * PDF 解析 —— 按页拆分，保留页码元数据
     */
    private List<Document> parsePdf(Resource resource) {
        PdfDocumentReaderConfig config = PdfDocumentReaderConfig.builder()
                .withPageExtractedTextFormatter(
                    // 去除多余空白，保留段落结构
                    new PagePdfDocumentReader.ExtractedTextFormatter.Builder()
                        .withNumberOfTopTextLinesToDelete(0)
                        .withNumberOfBottomTextLinesToDelete(0)
                        .withNumberOfLeftTextLinesToDelete(0)
                        .build())
                .withPagesPerDocument(1)  // 每页一个 Document
                .build();

        DocumentReader reader = new PagePdfDocumentReader(resource, config);
        List<Document> docs = reader.get();

        // 为每页添加来源元数据
        docs.forEach(doc -> {
            doc.getMetadata().put("source", resource.getFilename());
            doc.getMetadata().put("fileType", "pdf");
        });

        return docs;
    }

    /**
     * Markdown 解析 —— 按标题层级拆分
     */
    private List<Document> parseMarkdown(Resource resource) {
        MarkdownDocumentReaderConfig config = MarkdownDocumentReaderConfig.builder()
                .withHorizontalRuleCreateDocument(true)   // 水平线分割文档
                .withIncludeCodeBlock(true)               // 包含代码块
                .withIncludeBlockquote(true)              // 包含引用块
                .build();

        DocumentReader reader = new MarkdownDocumentReader(resource, config);
        List<Document> docs = reader.get();

        docs.forEach(doc -> {
            doc.getMetadata().put("source", resource.getFilename());
            doc.getMetadata().put("fileType", "markdown");
        });

        return docs;
    }

    /**
     * 纯文本解析
     */
    private List<Document> parseText(Resource resource) {
        TextReader reader = new TextReader(resource);
        List<Document> docs = reader.get();
        docs.forEach(doc -> {
            doc.getMetadata().put("source", resource.getFilename());
            doc.getMetadata().put("fileType", "text");
        });
        return docs;
    }

    private String getFileExtension(String filename) {
        int lastDot = filename.lastIndexOf('.');
        return lastDot > 0 ? filename.substring(lastDot + 1) : "";
    }
}
```

### 4.3 智能分块策略

```java
package com.example.graphrag.ingest;

import org.springframework.ai.document.Document;
import org.springframework.ai.document.DocumentSplitter;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class DocumentChunker {

    @Value("${graphrag.chunk.target-size:500}")
    private int targetSize;

    @Value("${graphrag.chunk.overlap-size:100}")
    private int overlapSize;

    @Value("${graphrag.chunk.min-size:100}")
    private int minSize;

    /**
     * 分块入口：先按语义边界切分，再按 token 大小切分
     */
    public List<Document> chunk(List<Document> documents) {
        List<Document> allChunks = new ArrayList<>();

        for (Document doc : documents) {
            // Step 1: 按 token 大小切分
            DocumentSplitter splitter = new TokenTextSplitter(
                    targetSize,    // defaultChunkSize
                    overlapSize,   // minChunkSizeChars (overlap)
                    minSize,       // minChunkSizeToMerge
                    10000,         // maxNumChunks
                    true           // keepSeparator
            );

            List<Document> chunks = splitter.apply(List.of(doc));

            // Step 2: 为每个 chunk 添加位置和上下文元数据
            for (int i = 0; i < chunks.size(); i++) {
                Document chunk = chunks.get(i);
                Map<String, Object> metadata = chunk.getMetadata();

                // 保留原始文档信息
                metadata.put("chunkIndex", i);
                metadata.put("totalChunks", chunks.size());
                metadata.put("parentDocId", doc.getId());

                // 添加上下文窗口信息（前一块/后一块的摘要，帮助检索时理解上下文）
                if (i > 0) {
                    String prevText = chunks.get(i - 1).getText();
                    metadata.put("prevChunkPreview",
                        prevText.substring(0, Math.min(100, prevText.length())));
                }
                if (i < chunks.size() - 1) {
                    String nextText = chunks.get(i + 1).getText();
                    metadata.put("nextChunkPreview",
                        nextText.substring(0, Math.min(100, nextText.length())));
                }
            }

            allChunks.addAll(chunks);
        }

        return allChunks;
    }
}
```

### 4.4 分块后处理——语义边界优化

对于结构化文档（如技术文档），纯 token 切分会截断句子和段落。建议增加一层**语义边界感知切分**：

```java
/**
 * 语义边界感知切分：在句号、换行、标题处优先切分
 */
public List<Document> semanticAwareChunk(List<Document> rawChunks) {
    List<Document> result = new ArrayList<>();

    for (Document chunk : rawChunks) {
        String text = chunk.getText();

        // 如果块末尾截断了句子，向后搜索最近的句号
        if (!text.endsWith(".") && !text.endsWith("。") && !text.endsWith("\n")) {
            int lastSentenceEnd = Math.max(
                text.lastIndexOf(". "),
                Math.max(text.lastIndexOf("。"), text.lastIndexOf("\n"))
            );
            if (lastSentenceEnd > minSize) {
                // 在句子边界处截断
                text = text.substring(0, lastSentenceEnd + 1);
                // 更新 chunk 内容
                chunk = new Document(text, chunk.getMetadata());
            }
        }
        result.add(chunk);
    }

    return result;
}
```

---

## 5. 三元组抽取

### 5.1 什么是三元组

三元组（Triple）是知识图谱的基本单位，表示为 **(主体 Subject, 谓词 Predicate, 客体 Object)**：

```
示例文本："Spring Boot 是由 Pivotal 团队开发的 Java 框架，Rod Johnson 是 Spring 框架的创始人。"

抽取的三元组：
  (Spring Boot, 开发者, Pivotal团队)
  (Spring Boot, 类型, Java框架)
  (Rod Johnson, 创建了, Spring框架)
  (Spring Boot, 基于于, Spring框架)   ← 隐含关系（可选抽取）
```

### 5.2 三元组数据结构定义

```java
package com.example.graphrag.extraction;

import java.util.List;

/**
 * 单个三元组
 */
public record Triple(
    String head,        // 主体实体（Head / Subject）
    String headType,    // 主体类型（Person/Organization/Concept/...）
    String relation,    // 关系/谓词（Predicate）
    String tail,        // 客体实体（Tail / Object）
    String tailType,    // 客体类型
    double confidence   // 置信度 0-1（LLM 自评）
) {}

/**
 * 单个 Chunk 的抽取结果
 */
public record ExtractionResult(
    String chunkId,         // 来源 chunk ID
    String sourceDoc,       // 来源文档名
    List<Triple> triples,   // 抽取的三元组列表
    List<String> entities   // 所有提及的实体（去重）
) {}
```

### 5.3 LLM 提示词设计（核心）

这是整个系统最关键的部分。提示词的质量直接决定三元组抽取的准确率。

#### 5.3.1 System Prompt（系统提示词）

```java
package com.example.graphrag.extraction;

public class TripleExtractionPrompts {

    /**
     * 系统提示词 —— 定义 LLM 的角色和任务
     */
    public static final String SYSTEM_PROMPT = """
        你是一个专业的知识图谱构建引擎，专门从文本中抽取实体和关系三元组。

        ## 你的任务
        仔细阅读输入文本，提取所有明确的实体和实体间的关系，以 (主体, 关系, 客体) 三元组的形式输出。

        ## 抽取规则

        ### 实体识别规则
        1. 实体必须是文本中明确提及的具体名词，包括但不限于：
           - 人物（如：Rod Johnson, 张三）
           - 组织机构（如：Pivotal, Apache软件基金会）
           - 技术概念（如：依赖注入, RESTful API）
           - 产品/项目（如：Spring Boot, Neo4j）
           - 地点（如：旧金山）
           - 事件（如：2015年收购）
        2. 排除代词（他/她/它/他们），必须解析为具体实体名
        3. 实体名称使用规范化的全称，不要用缩写
        4. 每个实体必须有类型标注，从以下类型中选择：
           Person, Organization, Technology, Product, Concept, Location,
           Event, Document, Method, Class, Module, Framework, Tool, Standard

        ### 关系抽取规则
        1. 关系必须简洁（1-4个词），使用动词或动名词
        2. 关系必须能准确描述两个实体间的语义连接
        3. 常见关系类型参考：
           - 创建/开发了 (created_by, developed_by)
           - 属于/隶属于 (belongs_to, part_of)
           - 依赖/基于 (depends_on, based_on)
           - 包含/由...组成 (contains, consists_of)
           - 使用/采用 (uses, adopts)
           - 位于 (located_in)
           - 发生于 (occurred_in)
           - 是...的作者 (authored_by)
           - 实现了 (implements)
           - 集成了 (integrates_with)
        4. 关系应当是具体的，不要使用过于泛化的关系（如"相关"）
        5. 只抽取文本直接支持的事实关系，不要推理或臆测

        ### 质量要求
        1. 每个三元组必须有充分的文本依据
        2. 优先抽取高质量、明确的关系
        3. 如果文本没有明确的关系，只抽取实体不抽取关系
        4. 为每个三元组给出 0-1 的置信度分数
        5. 置信度低于 0.5 的三元组不要输出

        ## 输出格式
        严格输出 JSON，不要输出任何其他文字、解释或 markdown 标记。
        """;
```

#### 5.3.2 User Prompt（用户提示词模板）

```java
    /**
     * 用户提示词模板 —— 包含 few-shot 示例和待抽取文本
     */
    public static final String USER_PROMPT_TEMPLATE = """
        ## 示例

        ### 输入文本
        "Spring Boot 是由 Pivotal 团队开发的 Java 框架，它简化了基于 Spring 的应用开发。Rod Johnson 在 2003 年创建了 Spring 框架。Spring Boot 内置了 Tomcat 服务器，并集成了 Spring Data JPA 和 Spring Security。"

        ### 输出
        {
          "entities": [
            {"name": "Spring Boot", "type": "Framework"},
            {"name": "Pivotal", "type": "Organization"},
            {"name": "Java", "type": "Technology"},
            {"name": "Rod Johnson", "type": "Person"},
            {"name": "Spring框架", "type": "Framework"},
            {"name": "Tomcat", "type": "Product"},
            {"name": "Spring Data JPA", "type": "Module"},
            {"name": "Spring Security", "type": "Module"}
          ],
          "triples": [
            {"head": "Spring Boot", "headType": "Framework", "relation": "developed_by", "tail": "Pivotal", "tailType": "Organization", "confidence": 0.95},
            {"head": "Spring Boot", "headType": "Framework", "relation": "is_a", "tail": "Java框架", "tailType": "Concept", "confidence": 0.9},
            {"head": "Spring Boot", "headType": "Framework", "relation": "simplifies", "tail": "Spring应用开发", "tailType": "Concept", "confidence": 0.85},
            {"head": "Rod Johnson", "headType": "Person", "relation": "created", "tail": "Spring框架", "tailType": "Framework", "confidence": 0.95},
            {"head": "Spring Boot", "headType": "Framework", "relation": "integrates_with", "tail": "Tomcat", "tailType": "Product", "confidence": 0.9},
            {"head": "Spring Boot", "headType": "Framework", "relation": "integrates_with", "tail": "Spring Data JPA", "tailType": "Module", "confidence": 0.9},
            {"head": "Spring Boot", "headType": "Framework", "relation": "integrates_with", "tail": "Spring Security", "tailType": "Module", "confidence": 0.9}
          ]
        }

        ---

        ## 现在请处理以下文本

        文档来源: {sourceDoc}
        片段编号: {chunkIndex}

        ### 待抽取文本
        {chunkText}

        ### 请输出 JSON（不要输出其他任何内容）
        """;
```

#### 5.3.3 实体消歧与合并提示词

```java
    /**
     * 实体消歧提示词 —— 用于判断两个实体是否指向同一实体
     */
    public static final String ENTITY_DISAMBIGUATION_PROMPT = """
        你是一个实体消歧专家。判断以下两个实体是否指向同一事物。

        实体1: 名称="{entity1Name}", 类型="{entity1Type}"
        实体2: 名称="{entity2Name}", 类型="{entity2Type}"

        上下文信息:
        {context}

        判断标准:
        1. 名称是否为同一实体的不同写法（如缩写、全称、别名）
        2. 类型是否兼容
        3. 上下文是否指向同一事物

        输出 JSON:
        {
          "isSameEntity": true/false,
          "canonicalName": "规范化名称（如果相同）",
          "reason": "判断理由"
        }
        """;
```

#### 5.3.4 关系类型规范化提示词

```java
    /**
     * 关系类型规范化提示词 —— 将自由文本关系映射到标准关系类型
     */
    public static final String RELATION_NORMALIZATION_PROMPT = """
        将以下抽取的关系谓词规范化为标准关系类型。

        待规范化的关系: {rawRelation}

        标准关系类型列表:
        - created_by / created (创建者/创建了)
        - developed_by / developed (开发者/开发了)
        - part_of / contains (属于/包含)
        - depends_on (依赖)
        - based_on (基于)
        - uses (使用)
        - integrates_with (集成)
        - implements (实现)
        - located_in (位于)
        - authored_by (作者)
        - manages (管理)
        - connects_to (连接)
        - related_to (相关，泛化关系，最后选择)

        如果没有完全匹配的标准类型，选择语义最接近的。
        如果关系过于特殊化，保留原始表达。

        只输出规范后的关系类型字符串，不要解释。
        """;
```

### 5.4 三元组抽取服务实现

```java
package com.example.graphrag.extraction;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class TripleExtractionService {

    private static final Logger log = LoggerFactory.getLogger(TripleExtractionService.class);

    private final ChatClient.Builder chatClientBuilder;
    private final ObjectMapper objectMapper;

    @Value("${graphrag.extraction.model:gpt-4o}")
    private String extractionModel;

    @Value("${graphrag.extraction.max-retries:3}")
    private int maxRetries;

    public TripleExtractionService(ChatClient.Builder chatClientBuilder,
                                    ObjectMapper objectMapper) {
        this.chatClientBuilder = chatClientBuilder;
        this.objectMapper = objectMapper;
    }

    /**
     * 从单个 Document chunk 抽取三元组
     */
    public ExtractionResult extractFromChunk(Document chunk) {
        String chunkText = chunk.getText();
        String sourceDoc = (String) chunk.getMetadata().getOrDefault("source", "unknown");
        int chunkIndex = (int) chunk.getMetadata().getOrDefault("chunkIndex", 0);

        // 构建提示词
        String userPrompt = TripleExtractionPrompts.USER_PROMPT_TEMPLATE
                .replace("{sourceDoc}", sourceDoc)
                .replace("{chunkIndex}", String.valueOf(chunkIndex))
                .replace("{chunkText}", chunkText);

        // 调用 LLM（带重试机制）
        String response = callLlmWithRetry(userPrompt);

        // 解析 JSON 响应
        return parseExtractionResult(response, chunk.getId(), sourceDoc);
    }

    /**
     * 批量抽取
     */
    public List<ExtractionResult> extractFromChunks(List<Document> chunks) {
        List<ExtractionResult> results = new ArrayList<>();

        for (Document chunk : chunks) {
            try {
                ExtractionResult result = extractFromChunk(chunk);
                results.add(result);

                log.info("Chunk {} 抽取完成: {} 个三元组, {} 个实体",
                    chunk.getId(),
                    result.triples().size(),
                    result.entities().size());

            } catch (Exception e) {
                log.error("Chunk {} 抽取失败: {}", chunk.getId(), e.getMessage(), e);
                // 失败的 chunk 跳过，不影响整体流程
            }
        }

        return results;
    }

    /**
     * 调用 LLM 并处理重试
     */
    private String callLlmWithRetry(String userPrompt) {
        ChatClient chatClient = chatClientBuilder.build();

        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                String response = chatClient.prompt()
                        .system(TripleExtractionPrompts.SYSTEM_PROMPT)
                        .user(userPrompt)
                        .options(options -> options
                            .model(extractionModel)
                            .temperature(0.0)
                            .maxTokens(4096))
                        .call()
                        .content();

                // 清理可能的 markdown 包裹
                if (response != null) {
                    response = response.trim();
                    if (response.startsWith("```json")) {
                        response = response.substring(7);
                    }
                    if (response.startsWith("```")) {
                        response = response.substring(3);
                    }
                    if (response.endsWith("```")) {
                        response = response.substring(0, response.length() - 3);
                    }
                    response = response.trim();
                }

                return response;

            } catch (Exception e) {
                log.warn("LLM 调用失败 (尝试 {}/{}): {}", attempt, maxRetries, e.getMessage());
                if (attempt == maxRetries) {
                    throw new RuntimeException("LLM 调用失败，已重试 " + maxRetries + " 次", e);
                }
                // 指数退避
                try {
                    Thread.sleep((long) (1000 * Math.pow(2, attempt - 1)));
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException(ie);
                }
            }
        }
        throw new RuntimeException("LLM 调用失败");
    }

    /**
     * 解析 LLM 返回的 JSON
     */
    private ExtractionResult parseExtractionResult(
            String jsonResponse, String chunkId, String sourceDoc) {

        try {
            JsonNode root = objectMapper.readTree(jsonResponse);

            // 解析实体列表
            List<String> entities = new ArrayList<>();
            JsonNode entitiesNode = root.path("entities");
            if (entitiesNode.isArray()) {
                for (JsonNode entity : entitiesNode) {
                    String name = entity.path("name").asText();
                    if (!name.isBlank()) {
                        entities.add(name);
                    }
                }
            }

            // 解析三元组列表
            List<Triple> triples = new ArrayList<>();
            JsonNode triplesNode = root.path("triples");
            if (triplesNode.isArray()) {
                for (JsonNode t : triplesNode) {
                    Triple triple = new Triple(
                        t.path("head").asText(),
                        t.path("headType").asText("Concept"),
                        t.path("relation").asText("related_to"),
                        t.path("tail").asText(),
                        t.path("tailType").asText("Concept"),
                        t.path("confidence").asDouble(0.8)
                    );
                    // 过滤无效三元组
                    if (!triple.head().isBlank() && !triple.tail().isBlank()
                        && !triple.relation().isBlank()) {
                        triples.add(triple);
                    }
                }
            }

            return new ExtractionResult(chunkId, sourceDoc, triples, entities);

        } catch (Exception e) {
            log.error("JSON 解析失败: {}\n原始响应: {}", e.getMessage(), jsonResponse);
            // 返回空结果，不中断流程
            return new ExtractionResult(chunkId, sourceDoc, List.of(), List.of());
        }
    }
}
```

### 5.5 实体合并与去重

不同 chunk 中可能抽取到指向同一实体的不同写法（如 "Spring Boot" 和 "spring-boot"）。需要合并：

```java
package com.example.graphrag.extraction;

import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class EntityMerger {

    /**
     * 合并和去重实体
     *
     * 策略：
     * 1. 精确匹配（忽略大小写、去除连字符/下划线/空格）
     * 2. 模糊匹配（编辑距离 < 阈值且类型相同）
     * 3. 可选：LLM 辅助消歧（高精度但慢）
     */
    public Map<String, String> buildEntityAliasMap(List<ExtractionResult> results) {
        // canonicalName -> 所有别名
        Map<String, Set<String>> aliasGroups = new HashMap<>();
        // 别名 -> 规范名
        Map<String, String> aliasToCanonical = new HashMap<>();

        // 收集所有实体
        for (ExtractionResult result : results) {
            for (Triple triple : result.triples()) {
                processEntity(triple.head(), triple.headType(),
                    aliasGroups, aliasToCanonical);
                processEntity(triple.tail(), triple.tailType(),
                    aliasGroups, aliasToCanonical);
            }
        }

        return aliasToCanonical;
    }

    private void processEntity(String name, String type,
                                Map<String, Set<String>> aliasGroups,
                                Map<String, String> aliasToCanonical) {
        String normalized = normalizeEntityName(name);

        // 检查是否已有规范名
        if (aliasToCanonical.containsKey(normalized)) {
            return; // 已存在
        }

        // 查找相似的已有实体
        String existingCanonical = findSimilarEntity(normalized, aliasGroups.keySet());
        if (existingCanonical != null) {
            // 合并到已有组
            aliasGroups.get(existingCanonical).add(name);
            aliasToCanonical.put(normalized, existingCanonical);
        } else {
            // 创建新组
            aliasGroups.put(name, new HashSet<>(Set.of(name)));
            aliasToCanonical.put(normalized, name);
        }
    }

    /**
     * 规范化实体名称：小写、去空格/连字符/下划线
     */
    private String normalizeEntityName(String name) {
        return name.toLowerCase()
                   .replaceAll("[\\s\\-_]", "")
                   .trim();
    }

    /**
     * 查找相似实体（简单编辑距离）
     */
    private String findSimilarEntity(String normalized, Set<String> existing) {
        for (String canon : existing) {
            String canonNorm = normalizeEntityName(canon);
            // 完全匹配
            if (canonNorm.equals(normalized)) {
                return canon;
            }
            // 包含关系（一个是另一个的前缀）
            if (canonNorm.contains(normalized) || normalized.contains(canonNorm)) {
                // 确保长度差异不大
                if (Math.abs(canonNorm.length() - normalized.length()) <= 3) {
                    return canon;
                }
            }
        }
        return null;
    }

    /**
     * 使用别名映射规范化所有三元组
     */
    public List<Triple> normalizeTriples(List<ExtractionResult> results) {
        Map<String, String> aliasMap = buildEntityAliasMap(results);
        List<Triple> normalized = new ArrayList<>();

        for (ExtractionResult result : results) {
            for (Triple triple : result.triples()) {
                String canonicalHead = aliasMap.getOrDefault(
                    normalizeEntityName(triple.head()), triple.head());
                String canonicalTail = aliasMap.getOrDefault(
                    normalizeEntityName(triple.tail()), triple.tail());

                normalized.add(new Triple(
                    canonicalHead, triple.headType(),
                    triple.relation(),
                    canonicalTail, triple.tailType(),
                    triple.confidence()
                ));
            }
        }

        return normalized;
    }
}
```

---

## 6. 三元数据的存储

### 6.1 图数据模型设计

```
节点标签 (Node Labels):
  ┌──────────────┐    ┌──────────────────┐    ┌──────────────┐
  │   Document   │    │      Chunk       │    │   Entity     │
  ├──────────────┤    ├──────────────────┤    ├──────────────┤
  │ id: String   │    │ id: String       │    │ name: String │
  │ title: String│    │ text: String     │    │ type: String │
  │ source: String│   │ embedding: float[]│   │ description  │
  │ fileType     │    │ chunkIndex: Int  │    │ (可选)        │
  │ createdAt    │    │ metadata: Map    │    │              │
  └──────┬───────┘    └────────┬─────────┘    └──────┬───────┘
         │                     │                     │
         │ HAS_CHUNK           │ MENTIONS            │
         └─────────────────────┴─────────────────────┘

关系类型 (Relationship Types):
  Document -[:HAS_CHUNK]-> Chunk         (文档包含分块)
  Chunk    -[:MENTIONS]->  Entity         (分块提及实体)
  Entity   -[:RELATION_TYPE]-> Entity     (实体间关系，动态关系类型)

  例如:
  Entity("Spring Boot") -[:DEVELOPED_BY]-> Entity("Pivotal")
  Entity("Rod Johnson") -[:CREATED]-> Entity("Spring框架")
```

### 6.2 Spring Data Neo4j 实体定义

```java
package com.example.graphrag.graph;

import org.springframework.data.neo4j.core.schema.*;

import java.util.List;
import java.util.Map;

/**
 * 实体节点
 */
@Node("Entity")
public class EntityNode {

    @Id
    @GeneratedValue
    private Long id;

    /** 实体名称（业务唯一键） */
    private String name;

    /** 实体类型 */
    private String type;

    /** 实体描述（可选，用于增强检索） */
    private String description;

    /** 出现次数（用于排序） */
    private int mentionCount;

    /** 关联的 chunk ID 列表 */
    @Relationship(type = "MENTIONED_IN", direction = Direction.INCOMING)
    private List<ChunkNode> mentionedInChunks;

    // 构造器、getter、setter 省略（使用 Lombok 或手写）
    public EntityNode() {}

    public EntityNode(String name, String type) {
        this.name = name;
        this.type = type;
        this.mentionCount = 1;
    }

    // getter / setter ...
}

/**
 * Chunk 节点（同时存储向量和文本）
 */
@Node("Chunk")
public class ChunkNode {

    @Id
    private String id;

    private String text;

    /** 向量嵌入（由 Spring AI VectorStore 管理） */
    @org.springframework.data.neo4j.core.schema.Property("embedding")
    @org.springframework.data.neo4j.core.schema.CompositeProperty
    private float[] embedding;

    private int chunkIndex;

    private Map<String, Object> metadata;

    @Relationship(type = "MENTIONS", direction = Direction.OUTGOING)
    private List<EntityNode> mentionedEntities;

    @Relationship(type = "HAS_CHUNK", direction = Direction.INCOMING)
    private DocumentNode parentDocument;

    // getter / setter ...
}

/**
 * Document 节点
 */
@Node("Document")
public class DocumentNode {

    @Id
    private String id;

    private String title;

    private String source;

    private String fileType;

    private String createdAt;

    @Relationship(type = "HAS_CHUNK", direction = Direction.OUTGOING)
    private List<ChunkNode> chunks;

    // getter / setter ...
}
```

### 6.3 图谱写入服务

```java
package com.example.graphrag.graph;

import com.example.graphrag.extraction.ExtractionResult;
import com.example.graphrag.extraction.Triple;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class GraphWriteService {

    private static final Logger log = LoggerFactory.getLogger(GraphWriteService.class);

    private final Neo4jClient neo4jClient;

    public GraphWriteService(Neo4jClient neo4jClient) {
        this.neo4jClient = neo4jClient;
    }

    /**
     * 写入文档节点
     */
    @Transactional
    public void saveDocument(String docId, String title, String source, String fileType) {
        String cypher = """
            MERGE (d:Document {id: $docId})
            SET d.title = $title,
                d.source = $source,
                d.fileType = $fileType,
                d.createdAt = datetime()
            """;

        neo4jClient.query(cypher)
                .bind(docId).to("docId")
                .bind(title).to("title")
                .bind(source).to("source")
                .bind(fileType).to("fileType")
                .run();
    }

    /**
     * 写入 Chunk 节点并关联到 Document
     */
    @Transactional
    public void saveChunk(String chunkId, String text, int chunkIndex,
                          Map<String, Object> metadata, String docId) {
        String cypher = """
            MATCH (d:Document {id: $docId})
            MERGE (c:Chunk {id: $chunkId})
            SET c.text = $text,
                c.chunkIndex = $chunkIndex,
                c.metadata = $metadata
            MERGE (d)-[:HAS_CHUNK]->(c)
            """;

        neo4jClient.query(cypher)
                .bind(chunkId).to("chunkId")
                .bind(text).to("text")
                .bind(chunkIndex).to("chunkIndex")
                .bind(metadata).to("metadata")
                .bind(docId).to("docId")
                .run();
    }

    /**
     * 批量写入实体和关系（三元组）
     *
     * 使用 MERGE 保证幂等性（重复写入不会创建重复节点）
     * 使用 APOC 批量操作提升性能
     */
    @Transactional
    public void saveTriples(List<ExtractionResult> results) {

        for (ExtractionResult result : results) {
            String chunkId = result.chunkId();

            for (Triple triple : result.triples()) {
                saveSingleTriple(triple, chunkId);
            }

            // 建立 Chunk -> Entity 的 MENTIONS 关系
            for (String entityName : result.entities()) {
                linkChunkToEntity(chunkId, entityName);
            }
        }

        log.info("成功写入 {} 个 chunk 的三元组数据", results.size());
    }

    /**
     * 写入单个三元组
     *
     * 关系类型是动态的（如 DEVELOPED_BY, CREATED_BY 等），
     * 因此使用 APOC 的 apoc.create.relationship 过程
     */
    private void saveSingleTriple(Triple triple, String chunkId) {
        // 将关系类型转为大写下划线格式：developed_by -> DEVELOPED_BY
        String relationType = triple.relation()
                .toUpperCase()
                .replaceAll("[^A-Z0-9_]", "_")
                .replaceAll("_+", "_");

        String cypher = """
            // MERGE 主体实体（存在则更新 mentionCount）
            MERGE (head:Entity {name: $headName, type: $headType})
            ON CREATE SET head.mentionCount = 1, head.createdAt = datetime()
            ON MATCH SET head.mentionCount = head.mentionCount + 1

            // MERGE 客体实体
            MERGE (tail:Entity {name: $tailName, type: $tailType})
            ON CREATE SET tail.mentionCount = 1, tail.createdAt = datetime()
            ON MATCH SET tail.mentionCount = tail.mentionCount + 1

            // 创建关系（带属性）
            WITH head, tail
            CALL apoc.merge.relationship(
                head,
                $relationType,
                {
                    confidence: $confidence,
                    sourceChunk: $chunkId,
                    sourceDoc: $sourceDoc,
                    createdAt: datetime()
                },
                {},
                tail,
                {}
            ) YIELD rel

            RETURN head, rel, tail
            """;

        try {
            neo4jClient.query(cypher)
                    .bind(triple.head()).to("headName")
                    .bind(triple.headType()).to("headType")
                    .bind(triple.tail()).to("tailName")
                    .bind(triple.tailType()).to("tailType")
                    .bind(relationType).to("relationType")
                    .bind(triple.confidence()).to("confidence")
                    .bind(chunkId).to("chunkId")
                    .bind(result.sourceDoc).to("sourceDoc")
                    .run();
        } catch (Exception e) {
            log.warn("写入三元组失败: ({})-[{}]->({}): {}",
                triple.head(), relationType, triple.tail(), e.getMessage());
        }
    }

    /**
     * 建立 Chunk -> Entity 的 MENTIONS 关系
     */
    private void linkChunkToEntity(String chunkId, String entityName) {
        String cypher = """
            MATCH (c:Chunk {id: $chunkId})
            MATCH (e:Entity) WHERE e.name = $entityName
            MERGE (c)-[:MENTIONS]->(e)
            """;

        neo4jClient.query(cypher)
                .bind(chunkId).to("chunkId")
                .bind(entityName).to("entityName")
                .run();
    }
}
```

### 6.4 Neo4j Repository（声明式查询）

```java
package com.example.graphrag.graph;

import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;

import java.util.List;

public interface EntityRepository extends Neo4jRepository<EntityNode, Long> {

    /**
     * 按名称查找实体
     */
    @Query("MATCH (e:Entity {name: $name}) RETURN e")
    EntityNode findByName(String name);

    /**
     * 按名称模糊查找实体（全文索引）
     */
    @Query("""
        CALL db.index.fulltext.queryNodes('entity_name_index', $keyword)
        YIELD node, score
        WHERE score > $minScore
        RETURN node, score
        ORDER BY score DESC
        LIMIT $limit
        """)
    List<EntityNode> searchByName(String keyword, double minScore, int limit);

    /**
     * 获取实体的邻居（1跳关系）
     */
    @Query("""
        MATCH (e:Entity {name: $name})-[r]-(neighbor:Entity)
        RETURN e, r, neighbor
        LIMIT $limit
        """)
    List<EntityNode> findNeighbors(String name, int limit);

    /**
     * 多跳查询（可配置深度）
     */
    @Query("""
        MATCH path = (e:Entity {name: $name})-[*1..$depth]-(related:Entity)
        RETURN path
        LIMIT $limit
        """)
    List<String> findMultiHopPaths(String name, int depth, int limit);
}
```

### 6.5 完整的文档摄入 Pipeline

```java
package com.example.graphrag.ingest;

import com.example.graphrag.extraction.ExtractionResult;
import com.example.graphrag.extraction.TripleExtractionService;
import com.example.graphrag.graph.GraphWriteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.Resource;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DocumentIngestService {

    private static final Logger log = LoggerFactory.getLogger(DocumentIngestService.class);

    private final DocumentParser parser;
    private final DocumentChunker chunker;
    private final TripleExtractionService extractionService;
    private final GraphWriteService graphWriteService;
    private final VectorStore vectorStore;  // Neo4jVectorStore 或其他

    public DocumentIngestService(DocumentParser parser,
                                  DocumentChunker chunker,
                                  TripleExtractionService extractionService,
                                  GraphWriteService graphWriteService,
                                  VectorStore vectorStore) {
        this.parser = parser;
        this.chunker = chunker;
        this.extractionService = extractionService;
        this.graphWriteService = graphWriteService;
        this.vectorStore = vectorStore;
    }

    /**
     * 完整的文档摄入流程
     */
    @Async  // 异步执行，避免阻塞
    public void ingest(Resource resource, String filename) {
        log.info("========== 开始摄入文档: {} ==========", filename);
        long startTime = System.currentTimeMillis();

        try {
            // Step 1: 解析文档
            log.info("Step 1: 解析文档...");
            List<Document> documents = parser.parse(resource, filename);
            log.info("  → 解析完成: {} 个页面/段落", documents.size());

            // Step 2: 创建文档节点
            String docId = "doc_" + System.currentTimeMillis();
            graphWriteService.saveDocument(docId, filename, filename, "auto");

            // Step 3: 分块
            log.info("Step 2: 文档分块...");
            List<Document> chunks = chunker.chunk(documents);
            log.info("  → 分块完成: {} 个 chunk", chunks.size());

            // Step 4: 存入向量库（Spring AI VectorStore 自动嵌入）
            log.info("Step 3: 向量嵌入与存储...");
            // 为每个 chunk 设置 docId 关联
            chunks.forEach(chunk -> chunk.getMetadata().put("docId", docId));
            vectorStore.add(chunks);
            log.info("  → 向量存储完成");

            // Step 5: 三元组抽取
            log.info("Step 4: 三元组抽取...");
            List<ExtractionResult> extractionResults =
                extractionService.extractFromChunks(chunks);

            int totalTriples = extractionResults.stream()
                .mapToInt(r -> r.triples().size())
                .sum();
            log.info("  → 抽取完成: {} 个三元组", totalTriples);

            // Step 6: 写入图谱
            log.info("Step 5: 写入知识图谱...");
            graphWriteService.saveTriples(extractionResults);
            log.info("  → 图谱写入完成");

            long duration = System.currentTimeMillis() - startTime;
            log.info("========== 文档摄入完成: {} (耗时 {}ms) ==========",
                filename, duration);

        } catch (Exception e) {
            log.error("文档摄入失败: {}", filename, e);
            throw new RuntimeException("文档摄入失败: " + e.getMessage(), e);
        }
    }
}
```

---

## 7. 三元数据的召回（图谱检索）

### 7.1 图谱检索策略

图谱检索分为三个阶段：

```
用户问题
    │
    ▼
┌─────────────────────────────┐
│ Step 1: 实体识别             │  从问题中识别关键实体
│ (LLM / 关键词匹配)           │  "Spring Boot的作者是谁？" → ["Spring Boot"]
└──────────────┬──────────────┘
               │
               ▼
┌─────────────────────────────┐
│ Step 2: 图遍历               │  从识别的实体出发，遍历 N 跳关系
│ (Cypher 多跳查询)           │  Spring Boot → DEVELOPED_BY → Pivotal
│                             │  Spring Boot → BASED_ON → Spring Framework
└──────────────┬──────────────┘
               │
               ▼
┌─────────────────────────────┐
│ Step 3: 关联 Chunk 召回      │  找到相关实体后，返回提及这些实体的 Chunk
│ (MENTIONS 关系反查)          │  Entity ← MENTIONS ← Chunk
└─────────────────────────────┘
```

### 7.2 问题实体识别服务

```java
package com.example.graphrag.retrieval;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class QueryEntityExtractor {

    private final ChatClient.Builder chatClientBuilder;

    public QueryEntityExtractor(ChatClient.Builder chatClientBuilder) {
        this.chatClientBuilder = chatClientBuilder;
    }

    private static final String ENTITY_EXTRACTION_PROMPT = """
        从以下用户问题中提取关键实体（名词、专有名词、技术术语）。

        用户问题: {question}

        规则:
        1. 只提取明确的实体，不要推测
        2. 实体应该适合在知识图谱中查找
        3. 返回 JSON 数组格式: ["实体1", "实体2", ...]
        4. 如果无法识别实体，返回空数组 []

        实体列表:
        """;

    /**
     * 使用 LLM 从用户问题中提取实体
     */
    public List<String> extractEntities(String question) {
        String prompt = ENTITY_EXTRACTION_PROMPT.replace("{question}", question);

        String response = chatClientBuilder.build()
                .prompt()
                .user(prompt)
                .options(options -> options.temperature(0.0))
                .call()
                .content();

        // 解析 JSON 数组
        try {
            return parseEntityList(response);
        } catch (Exception e) {
            // 如果 LLM 解析失败，退化为简单关键词分割
            return List.of(question.split("[\\s，。？！]+"));
        }
    }

    private List<String> parseEntityList(String json) {
        // 去除可能的 markdown 标记
        String cleaned = json.trim()
                .replaceAll("```json", "")
                .replaceAll("```", "")
                .trim();

        // 简单的 JSON 数组解析
        if (cleaned.startsWith("[")) {
            cleaned = cleaned.substring(1, cleaned.length() - 1);
            return java.util.Arrays.stream(cleaned.split(","))
                    .map(s -> s.replaceAll("[\"\\[\\]]", "").trim())
                    .filter(s -> !s.isEmpty())
                    .toList();
        }
        return List.of();
    }
}
```

### 7.3 图谱检索服务

```java
package com.example.graphrag.retrieval;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class GraphRetrievalService {

    private static final Logger log = LoggerFactory.getLogger(GraphRetrievalService.class);

    private final Neo4jClient neo4jClient;
    private final QueryEntityExtractor entityExtractor;

    @Value("${graphrag.graph.max-depth:3}")
    private int maxDepth;

    @Value("${graphrag.graph.max-nodes:50}")
    private int maxNodes;

    @Value("${graphrag.graph.min-score:0.5}")
    private double minScore;

    public GraphRetrievalService(Neo4jClient neo4jClient,
                                  QueryEntityExtractor entityExtractor) {
        this.neo4jClient = neo4jClient;
        this.entityExtractor = entityExtractor;
    }

    /**
     * 图谱检索入口
     *
     * @param question 用户问题
     * @return 图谱检索结果（包含实体、关系、关联 chunk）
     */
    public GraphRetrievalResult retrieve(String question) {
        long start = System.currentTimeMillis();

        // Step 1: 从问题中提取实体
        List<String> queryEntities = entityExtractor.extractEntities(question);
        log.info("问题实体识别: {}", queryEntities);

        if (queryEntities.isEmpty()) {
            return GraphRetrievalResult.empty();
        }

        // Step 2: 在图谱中匹配实体（全文搜索）
        List<MatchedEntity> matchedEntities = matchEntities(queryEntities);
        log.info("图谱实体匹配: {} 个", matchedEntities.size());

        if (matchedEntities.isEmpty()) {
            return GraphRetrievalResult.empty();
        }

        // Step 3: 多跳图遍历，发现关联实体和路径
        List<GraphPath> paths = traverseGraph(matchedEntities, maxDepth);
        log.info("图遍历结果: {} 条路径", paths.size());

        // Step 4: 通过 MENTIONS 关系反查关联 Chunk
        List<RelatedChunk> relatedChunks = findRelatedChunks(matchedEntities, paths);
        log.info("关联 Chunk: {} 个", relatedChunks.size());

        long duration = System.currentTimeMillis() - start;
        log.info("图谱检索完成 (耗时 {}ms)", duration);

        return new GraphRetrievalResult(
            matchedEntities, paths, relatedChunks, duration
        );
    }

    /**
     * Step 2: 使用全文索引匹配实体
     */
    private List<MatchedEntity> matchEntities(List<String> queryEntities) {
        List<MatchedEntity> results = new ArrayList<>();

        for (String entity : queryEntities) {
            String cypher = """
                CALL db.index.fulltext.queryNodes('entity_name_index', $keyword)
                YIELD node, score
                WHERE score >= $minScore
                RETURN node.name AS name,
                       node.type AS type,
                       node.description AS description,
                       node.mentionCount AS mentionCount,
                       score
                ORDER BY score DESC
                LIMIT 5
                """;

            Collection<MatchedEntity> matches = neo4jClient
                    .query(cypher)
                    .bind(entity).to("keyword")
                    .bind(minScore).to("minScore")
                    .fetchAs(MatchedEntity.class)
                    .mappedBy((typeSystem, record) -> new MatchedEntity(
                        record.get("name").asString(),
                        record.get("type").asString(),
                        record.get("description").isNull() ? "" :
                            record.get("description").asString(),
                        record.get("mentionCount").asInt(),
                        record.get("score").asDouble()
                    ))
                    .all();

            results.addAll(matches);
        }

        return results;
    }

    /**
     * Step 3: 多跳图遍历
     *
     * 从匹配的实体出发，遍历 1~N 跳的关系路径
     */
    private List<GraphPath> traverseGraph(List<MatchedEntity> matchedEntities, int depth) {
        List<GraphPath> allPaths = new ArrayList<>();

        for (MatchedEntity entity : matchedEntities) {
            // 使用可变长度路径查询
            String cypher = """
                MATCH path = (start:Entity {name: $entityName})
                      -[r*1..""" + depth + """聊]->(end:Entity)
                WHERE ALL(rel in r WHERE rel.confidence IS NULL OR rel.confidence > 0.5)
                WITH path, relationships(path) AS rels, nodes(path) AS ns
                UNWIND range(0, size(rels)-1) AS i
                RETURN
                    ns[i].name AS headName,
                    ns[i].type AS headType,
                    type(rels[i]) AS relation,
                    coalesce(rels[i].confidence, 0.8) AS confidence,
                    ns[i+1].name AS tailName,
                    ns[i+1].type AS tailType,
                    length(path) AS hopCount
                ORDER BY hopCount ASC, confidence DESC
                LIMIT $maxNodes
                """;

            // 注意：上面有个中文"聊"字是错误示例，实际应使用如下 Cypher：
            // 实际使用的 Cypher（修复版）：
            String actualCypher = """
                MATCH path = (start:Entity {name: $entityName})
                      -[r*1..""" + depth + """]->(end:Entity)
                WHERE ALL(rel in r WHERE rel.confidence IS NULL OR rel.confidence > 0.5)
                WITH path, relationships(path) AS rels, nodes(path) AS ns
                UNWIND range(0, size(rels)-1) AS i
                RETURN
                    ns[i].name AS headName,
                    ns[i].type AS headType,
                    type(rels[i]) AS relation,
                    coalesce(rels[i].confidence, 0.8) AS confidence,
                    ns[i+1].name AS tailName,
                    ns[i+1].type AS tailType,
                    length(path) AS hopCount
                ORDER BY hopCount ASC, confidence DESC
                LIMIT $maxNodes
                """;

            try {
                Collection<GraphPath> paths = neo4jClient
                        .query(actualCypher)
                        .bind(entity.name()).to("entityName")
                        .bind(maxNodes).to("maxNodes")
                        .fetchAs(GraphPath.class)
                        .mappedBy((typeSystem, record) -> new GraphPath(
                            record.get("headName").asString(),
                            record.get("headType").asString(),
                            record.get("relation").asString(),
                            record.get("tailName").asString(),
                            record.get("tailType").asString(),
                            record.get("confidence").asDouble(),
                            record.get("hopCount").asInt()
                        ))
                        .all();

                allPaths.addAll(paths);
            } catch (Exception e) {
                log.warn("图遍历失败 for entity {}: {}", entity.name(), e.getMessage());
            }
        }

        return allPaths;
    }

    /**
     * Step 4: 通过 MENTIONS 关系反查关联 Chunk
     */
    private List<RelatedChunk> findRelatedChunks(
            List<MatchedEntity> matchedEntities, List<GraphPath> paths) {

        // 收集所有涉及的实体名
        Set<String> allEntityNames = new HashSet<>();
        matchedEntities.forEach(e -> allEntityNames.add(e.name()));
        paths.forEach(p -> {
            allEntityNames.add(p.headName());
            allEntityNames.add(p.tailName());
        });

        if (allEntityNames.isEmpty()) {
            return List.of();
        }

        String cypher = """
            UNWIND $entityNames AS entityName
            MATCH (e:Entity {name: entityName})<-[:MENTIONS]-(c:Chunk)
            WITH c, collect(DISTINCT e.name) AS mentionedEntities,
                 count(DISTINCT e) AS entityCount
            RETURN
                c.id AS chunkId,
                c.text AS text,
                c.metadata AS metadata,
                mentionedEntities,
                entityCount
            ORDER BY entityCount DESC
            LIMIT $limit
            """;

        try {
            return new ArrayList<>(neo4jClient
                    .query(cypher)
                    .bind(allEntityNames).to("entityNames")
                    .bind(maxNodes).to("limit")
                    .fetchAs(RelatedChunk.class)
                    .mappedBy((typeSystem, record) -> new RelatedChunk(
                        record.get("chunkId").asString(),
                        record.get("text").asString(),
                        record.get("entityCount").asInt(),
                        new ArrayList<>(record.get("mentionedEntities")
                            .asList(org.neo4j.driver.Value::asString))
                    ))
                    .all());
        } catch (Exception e) {
            log.warn("关联 Chunk 查询失败: {}", e.getMessage());
            return List.of();
        }
    }
}

// ==================== 结果数据类 ====================

record MatchedEntity(String name, String type, String description,
                     int mentionCount, double score) {}

record GraphPath(String headName, String headType, String relation,
                 String tailName, String tailType,
                 double confidence, int hopCount) {}

record RelatedChunk(String chunkId, String text, int entityCount,
                    List<String> mentionedEntities) {}

record GraphRetrievalResult(
    List<MatchedEntity> matchedEntities,
    List<GraphPath> paths,
    List<RelatedChunk> relatedChunks,
    long durationMs
) {
    static GraphRetrievalResult empty() {
        return new GraphRetrievalResult(List.of(), List.of(), List.of(), 0);
    }
}
```

### 7.4 图谱检索的 Cypher 查询优化要点

| 要点 | 说明 |
|------|------|
| **使用全文索引** | `db.index.fulltext.queryNodes` 比遍历快几个数量级 |
| **限制遍历深度** | `*1..3` 限制最大跳数，防止爆炸式查询 |
| **过滤低置信度关系** | `WHERE rel.confidence > 0.5` 过滤噪音 |
| **LIMIT 结果数** | 防止返回过多数据 |
| **使用 APOC 路径扩展** | `apoc.path.expandConfig` 提供更灵活的遍历控制 |

**高级遍历查询（使用 APOC）**：

```cypher
// 使用 APOC 进行带过滤条件的路径扩展
CALL apoc.path.expandConfig(
    (start:Entity {name: $entityName}),
    {
        relationshipFilter: '>',
        minLevel: 1,
        maxLevel: 3,
        uniqueness: 'NODE_GLOBAL',
        limit: 50,
        filterStartNode: false,
        labelFilter: '+Entity'  // 只遍历 Entity 节点
    }
) YIELD path
RETURN path
LIMIT 50
```

---

## 8. 三路混合检索融合

### 8.1 混合检索编排服务

```java
package com.example.graphrag.retrieval;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class HybridRetrievalService {

    private static final Logger log = LoggerFactory.getLogger(HybridRetrievalService.class);

    private final VectorStore vectorStore;
    private final GraphRetrievalService graphRetrievalService;

    // 关键词检索（如果使用 Elasticsearch 等，注入对应 Bean）
    // private final KeywordSearchService keywordSearchService;

    @Value("${graphrag.hybrid.vector-weight:0.4}")
    private double vectorWeight;

    @Value("${graphrag.hybrid.keyword-weight:0.3}")
    private double keywordWeight;

    @Value("${graphrag.hybrid.graph-weight:0.3}")
    private double graphWeight;

    @Value("${graphrag.hybrid.top-k:10}")
    private int topK;

    public HybridRetrievalService(VectorStore vectorStore,
                                    GraphRetrievalService graphRetrievalService) {
        this.vectorStore = vectorStore;
        this.graphRetrievalService = graphRetrievalService;
    }

    /**
     * 三路混合检索
     */
    public HybridRetrievalResult retrieve(String question) {
        log.info("========== 开始混合检索 ==========");
        log.info("问题: {}", question);

        // ========== 1. 向量召回 ==========
        long t1 = System.currentTimeMillis();
        List<ScoredChunk> vectorResults = vectorSearch(question);
        log.info("向量召回: {} 条 ({}ms)", vectorResults.size(),
            System.currentTimeMillis() - t1);

        // ========== 2. 关键词召回 ==========
        long t2 = System.currentTimeMillis();
        List<ScoredChunk> keywordResults = keywordSearch(question);
        log.info("关键词召回: {} 条 ({}ms)", keywordResults.size(),
            System.currentTimeMillis() - t2);

        // ========== 3. 图谱召回 ==========
        long t3 = System.currentTimeMillis();
        GraphRetrievalResult graphResult = graphRetrievalService.retrieve(question);
        List<ScoredChunk> graphResults = convertGraphToChunks(graphResult);
        log.info("图谱召回: {} 条 ({}ms)", graphResults.size(),
            System.currentTimeMillis() - t3);

        // ========== 4. 融合排序 ==========
        List<ScoredChunk> fused = reciprocalRankFusion(
            vectorResults, keywordResults, graphResults);

        List<ScoredChunk> topResults = fused.stream()
            .limit(topK)
            .toList();

        log.info("融合后 Top-{} 结果", topResults.size());

        return new HybridRetrievalResult(
            topResults,
            vectorResults.size(),
            keywordResults.size(),
            graphResults.size(),
            graphResult
        );
    }

    /**
     * 向量召回
     */
    private List<ScoredChunk> vectorSearch(String question) {
        try {
            List<Document> docs = vectorStore.similaritySearch(
                SearchRequest.builder()
                    .query(question)
                    .topK(topK * 2)  // 多召回一些，后面融合
                    .similarityThreshold(0.5)
                    .build()
            );

            return docs.stream()
                .map(doc -> new ScoredChunk(
                    doc.getId(),
                    doc.getText(),
                    doc.getMetadata(),
                    doc.getScore() != null ? doc.getScore() : 0.5,
                    RetrievalSource.VECTOR
                ))
                .toList();
        } catch (Exception e) {
            log.warn("向量召回失败: {}", e.getMessage());
            return List.of();
        }
    }

    /**
     * 关键词召回
     *
     * 如果使用 Elasticsearch:
     *   return elasticsearchClient.search(s -> s.index("chunks")
     *       .query(q -> q.multiMatch(m -> m.query(question)
     *           .fields("text", "metadata.source"))), Document.class);
     *
     * 如果使用 Neo4j 全文索引:
     *   CALL db.index.fulltext.queryNodes('chunk_text_index', $question)
     */
    private List<ScoredChunk> keywordSearch(String question) {
        // TODO: 替换为你的关键词检索实现
        // 以下是 Neo4j 全文索引示例
        return List.of();  // 占位，接入你的关键词检索
    }

    /**
     * 将图谱检索结果转为 Chunk 列表
     */
    private List<ScoredChunk> convertGraphToChunks(GraphRetrievalResult graphResult) {
        return graphResult.relatedChunks().stream()
            .map(rc -> new ScoredChunk(
                rc.chunkId(),
                rc.text(),
                Map.of(
                    "source", "graph",
                    "entityCount", rc.entityCount(),
                    "mentionedEntities", rc.mentionedEntities()
                ),
                Math.min(1.0, rc.entityCount() * 0.2),  // 按命中实体数打分
                RetrievalSource.GRAPH
            ))
            .toList();
    }

    /**
     * 倒数排名融合（Reciprocal Rank Fusion, RRF）
     *
     * RRF 公式: score(d) = Σ (1 / (k + rank_i(d)))
     * 其中 k 通常取 60，rank_i(d) 是文档 d 在第 i 路检索中的排名
     */
    private List<ScoredChunk> reciprocalRankFusion(
            List<ScoredChunk> vectorResults,
            List<ScoredChunk> keywordResults,
            List<ScoredChunk> graphResults) {

        final int K = 60;  // RRF 常数
        Map<String, ScoredChunk> chunkMap = new HashMap<>();
        Map<String, Double> fusedScores = new HashMap<>();

        // 向量召回贡献
        applyRankScores(vectorResults, vectorWeight, K, chunkMap, fusedScores);
        // 关键词召回贡献
        applyRankScores(keywordResults, keywordWeight, K, chunkMap, fusedScores);
        // 图谱召回贡献
        applyRankScores(graphResults, graphWeight, K, chunkMap, fusedScores);

        // 按融合分数排序
        return fusedScores.entrySet().stream()
            .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
            .map(e -> {
                ScoredChunk chunk = chunkMap.get(e.getKey());
                return new ScoredChunk(
                    chunk.chunkId(),
                    chunk.text(),
                    chunk.metadata(),
                    e.getValue(),  // 更新为融合分数
                    chunk.source()
                );
            })
            .toList();
    }

    private void applyRankScores(List<ScoredChunk> results,
                                  double weight, int k,
                                  Map<String, ScoredChunk> chunkMap,
                                  Map<String, Double> fusedScores) {
        for (int i = 0; i < results.size(); i++) {
            ScoredChunk chunk = results.get(i);
            String chunkId = chunk.chunkId();

            chunkMap.putIfAbsent(chunkId, chunk);

            double rankScore = weight * (1.0 / (k + i + 1));
            fusedScores.merge(chunkId, rankScore, Double::sum);
        }
    }
}

// ==================== 数据类 ====================

enum RetrievalSource { VECTOR, KEYWORD, GRAPH }

record ScoredChunk(String chunkId, String text, Map<String, Object> metadata,
                   double score, RetrievalSource source) {}

record HybridRetrievalResult(
    List<ScoredChunk> topChunks,
    int vectorCount,
    int keywordCount,
    int graphCount,
    GraphRetrievalResult graphResult
) {}
```

### 8.2 上下文组装与答案生成

```java
package com.example.graphrag.retrieval;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class GraphRagChatService {

    private final ChatClient.Builder chatClientBuilder;
    private final HybridRetrievalService hybridRetrievalService;

    public GraphRagChatService(ChatClient.Builder chatClientBuilder,
                                HybridRetrievalService hybridRetrievalService) {
        this.chatClientBuilder = chatClientBuilder;
        this.hybridRetrievalService = hybridRetrievalService;
    }

    private static final String ANSWER_PROMPT = """
        你是一个专业的知识助手。请根据以下检索到的上下文信息回答用户的问题。

        ## 检索到的文档片段
        {documents}

        ## 知识图谱中的关系信息
        {graphRelations}

        ## 回答要求
        1. 优先使用文档片段中的内容回答
        2. 如果文档片段信息不足，参考知识图谱中的关系信息
        3. 回答时标注信息来源（文档片段编号或图谱关系）
        4. 如果上下文信息不足以回答问题，明确说明"根据现有知识库无法回答此问题"
        5. 不要编造或推测不在上下文中的信息

        ## 用户问题
        {question}
        """;

    /**
     * GraphRAG 对话
     */
    public GraphRagAnswer chat(String question) {
        // 1. 混合检索
        HybridRetrievalResult result = hybridRetrievalService.retrieve(question);

        // 2. 组装上下文
        String documentContext = buildDocumentContext(result.topChunks());
        String graphContext = buildGraphContext(result.graphResult());

        // 3. 调用 LLM 生成答案
        String prompt = ANSWER_PROMPT
                .replace("{documents}", documentContext)
                .replace("{graphRelations}", graphContext)
                .replace("{question}", question);

        String answer = chatClientBuilder.build()
                .prompt()
                .user(prompt)
                .options(options -> options.temperature(0.3))
                .call()
                .content();

        return new GraphRagAnswer(
            answer,
            question,
            result.topChunks().stream().map(c -> c.chunkId()).toList(),
            result.graphResult().paths().size(),
            result.vectorCount(),
            result.keywordCount(),
            result.graphCount()
        );
    }

    private String buildDocumentContext(List<ScoredChunk> chunks) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < chunks.size(); i++) {
            ScoredChunk chunk = chunks.get(i);
            sb.append("【片段 ").append(i + 1).append("】(来源: ")
              .append(chunk.source()).append(")\n")
              .append(chunk.text())
              .append("\n\n");
        }
        return sb.toString();
    }

    private String buildGraphContext(GraphRetrievalResult graphResult) {
        if (graphResult.paths().isEmpty()) {
            return "未找到相关图谱关系";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("从知识图谱中发现以下关系路径：\n\n");

        for (GraphPath path : graphResult.paths()) {
            sb.append("  ").append(path.headName())
              .append(" --[").append(path.relation()).append("]--> ")
              .append(path.tailName())
              .append(" (置信度: ").append(path.confidence()).append(")\n");
        }

        return sb.toString();
    }
}

record GraphRagAnswer(
    String answer,
    String question,
    List<String> sourceChunkIds,
    int graphPathCount,
    int vectorCount,
    int keywordCount,
    int graphCount
) {}
```

---

## 9. 前端知识图谱可视化

### 9.1 后端 API 设计

```java
package com.example.graphrag.controller;

import com.example.graphrag.retrieval.*;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/graph")
public class GraphController {

    private final GraphRetrievalService graphRetrievalService;
    private final GraphRagChatService chatService;

    public GraphController(GraphRetrievalService graphRetrievalService,
                            GraphRagChatService chatService) {
        this.graphRetrievalService = graphRetrievalService;
        this.chatService = chatService;
    }

    /**
     * 图谱检索 + 可视化数据
     *
     * 返回 ECharts/G6 格式的节点和边数据
     */
    @GetMapping("/search")
    public GraphVisualizationData searchGraph(@RequestParam String question) {
        GraphRetrievalResult result = graphRetrievalService.retrieve(question);
        return buildVisualizationData(result);
    }

    /**
     * GraphRAG 对话
     */
    @PostMapping("/chat")
    public GraphRagAnswer chat(@RequestBody Map<String, String> body) {
        String question = body.get("question");
        return chatService.chat(question);
    }

    /**
     * 获取完整子图（用于全览）
     */
    @GetMapping("/subgraph")
    public GraphVisualizationData getSubgraph(
            @RequestParam(required = false) String entityName,
            @RequestParam(defaultValue = "2") int depth,
            @RequestParam(defaultValue = "100") int limit) {

        // 如果指定了实体名，获取以该实体为中心的子图
        // 否则获取全图的采样子图
        // ... 实现 Cypher 查询并返回
        return null;  // 实现略
    }

    /**
     * 将图谱检索结果转为前端可视化格式
     */
    private GraphVisualizationData buildVisualizationData(GraphRetrievalResult result) {
        List<GraphNode> nodes = new ArrayList<>();
        List<GraphEdge> edges = new ArrayList<>();
        Set<String> nodeIds = new HashSet<>();

        // 添加匹配的实体节点
        for (MatchedEntity entity : result.matchedEntities()) {
            String id = entity.name();
            if (nodeIds.add(id)) {
                nodes.add(new GraphNode(
                    id,
                    entity.name(),
                    entity.type(),
                    "matched",  // 类别：匹配的实体
                    entity.mentionCount(),
                    entity.score()
                ));
            }
        }

        // 添加关系路径中的实体和边
        for (GraphPath path : result.paths()) {
            // 添加头节点
            if (nodeIds.add(path.headName())) {
                nodes.add(new GraphNode(
                    path.headName(),
                    path.headName(),
                    path.headType(),
                    "related",  // 类别：关联实体
                    0,
                    path.confidence()
                ));
            }
            // 添加尾节点
            if (nodeIds.add(path.tailName())) {
                nodes.add(new GraphNode(
                    path.tailName(),
                    path.tailName(),
                    path.tailType(),
                    "related",
                    0,
                    path.confidence()
                ));
            }
            // 添加边
            edges.add(new GraphEdge(
                path.headName(),
                path.tailName(),
                path.relation(),
                path.confidence(),
                path.hopCount()
            ));
        }

        return new GraphVisualizationData(nodes, edges, result.durationMs());
    }
}

// ==================== 可视化数据结构 ====================

record GraphVisualizationData(
    List<GraphNode> nodes,
    List<GraphEdge> edges,
    long durationMs
) {}

record GraphNode(
    String id,
    String name,
    String type,       // Entity 类型
    String category,   // 可视化分类: matched / related
    int mentionCount,
    double score
) {}

record GraphEdge(
    String source,
    String target,
    String relation,   // 关系类型
    double confidence,
    int hopCount
) {}
```

### 9.2 前端可视化方案选型

| 方案 | 适用场景 | 优点 | 缺点 |
|------|---------|------|------|
| **ECharts Graph** | 通用可视化、中后台 | 中文文档好、生态成熟、力导向布局 | 大规模图性能一般 |
| **AntV G6** | 高度自定义交互 | 动态更新、事件丰富、React/Vue 友好 | 学习曲线较陡 |
| **Cytoscape.js** | 复杂网络分析 | 布局算法丰富、性能好 | API 风格独特 |
| **Neo4j NVL** | Neo4j 原生集成 | 官方支持、样式丰富 | 需要配合 Neo4j 数据格式 |
| **react-force-graph** | 大规模图、3D 展示 | WebGL 渲染、性能好 | 仅 React |

**推荐方案：ECharts（通用场景）或 AntV G6（需要丰富交互）**

### 9.3 ECharts 知识图谱组件（完整代码）

```html
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>知识图谱可视化</title>
    <script src="https://cdn.jsdelivr.net/npm/echarts@5.5.0/dist/echarts.min.js"></script>
    <style>
        * { margin: 0; padding: 0; box-sizing: border-box; }
        body {
            font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif;
            background: #f5f7fa;
            height: 100vh;
            display: flex;
            flex-direction: column;
        }
        .toolbar {
            padding: 16px 24px;
            background: white;
            box-shadow: 0 2px 8px rgba(0,0,0,0.06);
            display: flex;
            gap: 12px;
            align-items: center;
        }
        .toolbar input {
            flex: 1;
            padding: 8px 16px;
            border: 1px solid #d9d9d9;
            border-radius: 6px;
            font-size: 14px;
            outline: none;
        }
        .toolbar input:focus { border-color: #1890ff; }
        .toolbar button {
            padding: 8px 24px;
            background: #1890ff;
            color: white;
            border: none;
            border-radius: 6px;
            cursor: pointer;
            font-size: 14px;
        }
        .toolbar button:hover { background: #40a9ff; }
        #graph-container {
            flex: 1;
            background: white;
            margin: 12px;
            border-radius: 8px;
            box-shadow: 0 2px 8px rgba(0,0,0,0.06);
        }
        .info-panel {
            position: absolute;
            top: 80px;
            right: 24px;
            width: 280px;
            background: white;
            border-radius: 8px;
            box-shadow: 0 4px 16px rgba(0,0,0,0.12);
            padding: 16px;
            display: none;
            z-index: 100;
        }
        .info-panel h3 {
            margin-bottom: 12px;
            color: #1890ff;
        }
        .info-panel .info-row {
            margin-bottom: 8px;
            font-size: 13px;
        }
        .info-panel .info-label {
            color: #999;
            display: inline-block;
            width: 60px;
        }
        .stats {
            position: absolute;
            bottom: 24px;
            left: 24px;
            background: rgba(255,255,255,0.9);
            padding: 12px 20px;
            border-radius: 8px;
            box-shadow: 0 2px 8px rgba(0,0,0,0.08);
            font-size: 13px;
            color: #666;
            z-index: 100;
        }
    </style>
</head>
<body>
    <div class="toolbar">
        <input type="text" id="questionInput" placeholder="输入问题，查看关联知识图谱..."
               value="Spring Boot 的作者还创建了哪些项目？">
        <button onclick="searchGraph()">搜索图谱</button>
        <button onclick="resetLayout()">重置布局</button>
    </div>

    <div id="graph-container"></div>

    <div class="info-panel" id="infoPanel">
        <h3 id="infoTitle"></h3>
        <div id="infoContent"></div>
    </div>

    <div class="stats" id="stats">就绪</div>

    <script>
        let chart = null;
        let currentData = { nodes: [], links: [] };

        // 实体类型颜色映射
        const TYPE_COLORS = {
            'Person': '#ff6b6b',
            'Organization': '#4ecdc4',
            'Technology': '#45b7d1',
            'Product': '#f9ca24',
            'Framework': '#6c5ce7',
            'Module': '#a29bfe',
            'Concept': '#fd79a8',
            'Location': '#00cec9',
            'Event': '#e17055',
            'Document': '#74b9ff',
            'Method': '#55efc4',
            'Class': '#ffeaa7',
            'Tool': '#dfe6e9',
            'Standard': '#b2bec3',
            'default': '#95a5a6'
        };

        // 初始化图表
        function initChart() {
            const container = document.getElementById('graph-container');
            chart = echarts.init(container);

            // 节点点击事件
            chart.on('click', function(params) {
                if (params.dataType === 'node') {
                    showNodeInfo(params.data);
                }
            });

            // 边点击事件
            chart.on('click', function(params) {
                if (params.dataType === 'edge') {
                    showEdgeInfo(params.data);
                }
            });

            window.addEventListener('resize', () => chart.resize());
        }

        // 搜索图谱
        async function searchGraph() {
            const question = document.getElementById('questionInput').value;
            if (!question.trim()) return;

            document.getElementById('stats').textContent = '正在检索...';

            try {
                const response = await fetch(
                    `/api/graph/search?question=${encodeURIComponent(question)}`
                );
                const data = await response.json();

                renderGraph(data);
                document.getElementById('stats').textContent =
                    `节点: ${data.nodes.length} | 边: ${data.edges.length} | 耗时: ${data.durationMs}ms`;
            } catch (error) {
                document.getElementById('stats').textContent = '检索失败: ' + error.message;
            }
        }

        // 渲染图谱
        function renderGraph(data) {
            const nodes = data.nodes.map(node => ({
                id: node.id,
                name: node.name,
                symbolSize: Math.max(20, Math.min(60, 20 + node.mentionCount * 3)),
                category: node.type,
                itemStyle: {
                    color: TYPE_COLORS[node.type] || TYPE_COLORS['default'],
                    borderColor: node.category === 'matched' ? '#ff4757' : 'transparent',
                    borderWidth: node.category === 'matched' ? 3 : 0,
                    shadowBlur: node.category === 'matched' ? 10 : 0,
                    shadowColor: 'rgba(255, 71, 87, 0.5)'
                },
                label: { show: true, fontSize: 12 },
                data: node  // 保留原始数据
            }));

            const links = data.edges.map(edge => ({
                source: edge.source,
                target: edge.target,
                value: edge.relation,
                lineStyle: {
                    width: Math.max(1, edge.confidence * 3),
                    color: edge.hopCount === 1 ? '#ccc' : '#eee',
                    curveness: 0.2
                },
                label: {
                    show: true,
                    formatter: edge.relation,
                    fontSize: 10,
                    color: '#666',
                    backgroundColor: 'rgba(255,255,255,0.8)',
                    padding: [2, 4],
                    borderRadius: 3
                },
                data: edge
            }));

            // 分类（用于图例）
            const categories = [...new Set(data.nodes.map(n => n.type))]
                .map(type => ({ name: type }));

            const option = {
                tooltip: {
                    formatter: function(params) {
                        if (params.dataType === 'node') {
                            return `<b>${params.data.name}</b><br/>类型: ${params.data.category}`;
                        }
                        return params.data.value;
                    }
                },
                legend: {
                    data: categories.map(c => c.name),
                    bottom: 10,
                    textStyle: { fontSize: 12 }
                },
                animationDuration: 1500,
                animationEasingUpdate: 'quinticInOut',
                series: [{
                    type: 'graph',
                    layout: 'force',
                    data: nodes,
                    links: links,
                    categories: categories,
                    roam: true,
                    draggable: true,
                    label: {
                        show: true,
                        position: 'right',
                        fontSize: 12,
                        color: '#333'
                    },
                    force: {
                        repulsion: 400,
                        edgeLength: [100, 200],
                        gravity: 0.1,
                        friction: 0.6,
                        layoutAnimation: true
                    },
                    emphasis: {
                        focus: 'adjacency',
                        label: { show: true, fontWeight: 'bold' },
                        lineStyle: { width: 4 }
                    },
                    lineStyle: { color: '#aaa', curveness: 0.3 }
                }]
            };

            chart.setOption(option, true);
            currentData = { nodes, links };
        }

        // 显示节点详情
        function showNodeInfo(nodeData) {
            const panel = document.getElementById('infoPanel');
            const title = document.getElementById('infoTitle');
            const content = document.getElementById('infoContent');

            const d = nodeData.data || nodeData;
            title.textContent = d.name;

            content.innerHTML = `
                <div class="info-row"><span class="info-label">类型:</span> ${d.type}</div>
                <div class="info-row"><span class="info-label">提及次数:</span> ${d.mentionCount || 0}</div>
                <div class="info-row"><span class="info-label">匹配分数:</span> ${(d.score || 0).toFixed(3)}</div>
                <div class="info-row"><span class="info-label">类别:</span> ${d.category}</div>
            `;

            panel.style.display = 'block';
        }

        // 显示边详情
        function showEdgeInfo(edgeData) {
            const panel = document.getElementById('infoPanel');
            const title = document.getElementById('infoTitle');
            const content = document.getElementById('infoContent');

            const d = edgeData.data || edgeData;
            title.textContent = d.relation || d.value;

            content.innerHTML = `
                <div class="info-row"><span class="info-label">关系:</span> ${d.relation || d.value}</div>
                <div class="info-row"><span class="info-label">起点:</span> ${d.source}</div>
                <div class="info-row"><span class="info-label">终点:</span> ${d.target}</div>
                <div class="info-row"><span class="info-label">置信度:</span> ${(d.confidence || 0).toFixed(3)}</div>
                <div class="info-row"><span class="info-label">跳数:</span> ${d.hopCount || 1}</div>
            `;

            panel.style.display = 'block';
        }

        // 重置布局
        function resetLayout() {
            if (chart) {
                chart.setOption({
                    series: [{
                        force: { layoutAnimation: true }
                    }]
                });
            }
        }

        // 初始化
        initChart();
    </script>
</body>
</html>
```

### 9.4 AntV G6 方案（React 组件）

如果你的前端使用 React，推荐使用 AntV G6 实现更丰富的交互：

```jsx
import React, { useRef, useEffect, useState } from 'react';
import G6 from '@antv/g6';

const KnowledgeGraph = ({ question }) => {
  const containerRef = useRef(null);
  const graphRef = useRef(null);
  const [stats, setStats] = useState({ nodes: 0, edges: 0 });

  useEffect(() => {
    if (!containerRef.current) return;

    // 初始化 G6 图实例
    graphRef.current = new G6.Graph({
      container: containerRef.current,
      width: containerRef.current.clientWidth,
      height: containerRef.current.clientHeight,
      modes: {
        default: ['drag-node', 'zoom-canvas', 'drag-canvas'],
      },
      layout: {
        type: 'force',
        preventOverlap: true,
        nodeStrength: -300,
        edgeStrength: 0.1,
        collideStrength: 0.8,
        alpha: 0.3,
      },
      defaultNode: {
        type: 'circle',
        size: 30,
        style: { fill: '#C6E5FF', stroke: '#5B8FF9', lineWidth: 2 },
        labelCfg: { style: { fontSize: 12, fill: '#333' } },
      },
      defaultEdge: {
        type: 'quadratic',
        style: { stroke: '#aaa', lineWidth: 1, endArrow: true },
        labelCfg: { style: { fontSize: 10, fill: '#666' } },
      },
      nodeStateStyles: {
        selected: { shadowBlur: 10, shadowColor: '#1890ff', lineWidth: 3 },
      },
    });

    // 节点点击事件
    graphRef.current.on('node:click', (evt) => {
      const node = evt.item;
      graphRef.current.setItemState(node, 'selected', true);
      console.log('选中节点:', node.getModel());
    });

    // 画布点击清除选中
    graphRef.current.on('canvas:click', () => {
      graphRef.current.getNodes().forEach(node => {
        graphRef.current.clearItemStates(node, 'selected');
      });
    });

    // 窗口大小变化
    const handleResize = () => {
      if (graphRef.current && containerRef.current) {
        graphRef.current.changeSize(
          containerRef.current.clientWidth,
          containerRef.current.clientHeight
        );
      }
    };
    window.addEventListener('resize', handleResize);

    return () => {
      window.removeEventListener('resize', handleResize);
      graphRef.current?.destroy();
    };
  }, []);

  // 搜索并加载图谱数据
  useEffect(() => {
    if (!question || !graphRef.current) return;

    fetch(`/api/graph/search?question=${encodeURIComponent(question)}`)
      .then(res => res.json())
      .then(data => {
        // 转换数据格式
        const nodes = data.nodes.map(n => ({
          id: n.id,
          label: n.name,
          // 根据类型设置颜色
          style: {
            fill: getTypeColor(n.type),
            stroke: n.category === 'matched' ? '#ff4757' : '#5B8FF9',
            lineWidth: n.category === 'matched' ? 3 : 1,
          },
          size: Math.max(20, Math.min(50, 20 + n.mentionCount * 2)),
          raw: n,
        }));

        const edges = data.edges.map((e, i) => ({
          id: `edge-${i}`,
          source: e.source,
          target: e.target,
          label: e.relation,
          raw: e,
        }));

        graphRef.current.data({ nodes, edges });
        graphRef.current.render();
        setStats({ nodes: nodes.length, edges: edges.length });
      });
  }, [question]);

  return (
    <div style={{ position: 'relative', height: '100%' }}>
      <div ref={containerRef} style={{ width: '100%', height: '100%' }} />
      <div style={{
        position: 'absolute', bottom: 16, left: 16,
        background: 'rgba(255,255,255,0.9)', padding: '8px 16px',
        borderRadius: 8, fontSize: 13, color: '#666'
      }}>
        节点: {stats.nodes} | 边: {stats.edges}
      </div>
    </div>
  );
};

function getTypeColor(type) {
  const colors = {
    Person: '#ff6b6b', Organization: '#4ecdc4', Technology: '#45b7d1',
    Product: '#f9ca24', Framework: '#6c5ce7', Concept: '#fd79a8',
    default: '#95a5a6'
  };
  return colors[type] || colors.default;
}

export default KnowledgeGraph;
```

---

## 10. 完整流程串联与最佳实践

### 10.1 端到端流程总结

```
┌─────────────────────────────────────────────────────────────────────┐
│                     文档摄入阶段 (离线)                              │
│                                                                     │
│  1. 用户上传文档 (PDF/MD/TXT)                                       │
│     ↓                                                               │
│  2. DocumentParser 解析文档 → List<Document>                        │
│     ↓                                                               │
│  3. DocumentChunker 分块 → List<Chunk>                              │
│     ↓                                                               │
│  4. 并行写入:                                                       │
│     ├→ VectorStore.add(chunks)           → 向量库 (嵌入+文本)       │
│     ├→ TripleExtractionService.extract() → LLM 抽取三元组           │
│     │    └→ EntityMerger 合并去重                                    │
│     │    └→ GraphWriteService.saveTriples() → Neo4j 图谱            │
│     └→ 全文索引 (ES/Neo4j全文)           → 关键词库                 │
└─────────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────────┐
│                     查询阶段 (在线)                                 │
│                                                                     │
│  1. 用户提问                                                        │
│     ↓                                                               │
│  2. HybridRetrievalService 并行检索:                                │
│     ├→ VectorStore.similaritySearch()     → 向量召回 Top-K          │
│     ├→ KeywordSearchService.search()      → 关键词召回 Top-K        │
│     └→ GraphRetrievalService.retrieve():                            │
│         ├→ QueryEntityExtractor.extractEntities() (LLM)             │
│         ├→ 全文索引匹配实体                                          │
│         ├→ 多跳图遍历 (Cypher)                                      │
│         └→ MENTIONS 反查关联 Chunk                                  │
│     ↓                                                               │
│  3. Reciprocal Rank Fusion 融合排序                                 │
│     ↓                                                               │
│  4. 上下文组装 (文档片段 + 图谱关系)                                 │
│     ↓                                                               │
│  5. ChatClient 调用 LLM 生成答案                                    │
│     ↓                                                               │
│  6. 返回答案 + 来源追溯 + 图谱可视化数据                             │
└─────────────────────────────────────────────────────────────────────┘
```

### 10.2 REST API 端点汇总

| 方法 | 路径 | 功能 | 说明 |
|------|------|------|------|
| POST | `/api/ingest` | 文档摄入 | 上传文件，触发解析+嵌入+三元组抽取 |
| POST | `/api/graph/chat` | GraphRAG 对话 | 三路混合检索 + LLM 生成 |
| GET | `/api/graph/search` | 图谱检索 | 返回图谱可视化数据 (节点+边) |
| GET | `/api/graph/subgraph` | 子图获取 | 获取指定实体周围的子图 |
| GET | `/api/graph/entity/{name}` | 实体详情 | 查看实体属性和关联关系 |

### 10.3 性能优化建议

| 优化点 | 方案 | 预期收益 |
|--------|------|---------|
| **三元组抽取批量化** | 将多个 chunk 合并为一个 prompt 发送 | 减少 60%+ LLM 调用次数 |
| **向量嵌入缓存** | 对相同文本跳过重复嵌入 | 节省 API 费用 |
| **图谱写入批量化** | 使用 `UNWIND` + `apoc.periodic.iterate` | 10x+ 写入速度 |
| **检索并行化** | 三路检索使用 `CompletableFuture.allOf()` | 总延迟降低 40% |
| **实体识别缓存** | 缓存常见问题的实体识别结果 | 重复查询秒级响应 |
| **图谱预计算** | 预先计算高频实体的 2 跳邻居 | 查询延迟 < 100ms |

### 10.4 完整摄入 API 示例

```java
package com.example.graphrag.controller;

import com.example.graphrag.ingest.DocumentIngestService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class IngestController {

    private final DocumentIngestService ingestService;

    public IngestController(DocumentIngestService ingestService) {
        this.ingestService = ingestService;
    }

    @PostMapping("/ingest")
    public Map<String, String> ingest(@RequestParam("file") MultipartFile file)
            throws IOException {

        // 保存临时文件
        Path tempFile = Files.createTempFile("ingest_", "_" + file.getOriginalFilename());
        file.transferTo(tempFile.toFile());

        // 异步摄入
        ingestService.ingest(
            new org.springframework.core.io.FileSystemResource(tempFile.toFile()),
            file.getOriginalFilename()
        );

        return Map.of(
            "status", "accepted",
            "filename", file.getOriginalFilename(),
            "message", "文档正在后台处理中，包含向量嵌入和三元组抽取"
        );
    }
}
```

### 10.5 关键注意事项

1. **Neo4j 向量索引名一致性**：`application.yml` 中的 `spring.ai.vectorstore.neo4j.index-name` 必须与 Neo4j 中创建的向量索引名完全一致，否则运行时报错且不易排查。

2. **Chunk 节点属性映射**：Spring AI 的 `Neo4jVectorStore` 使用 `id` 和 `text` 作为标准属性名。如果自定义了属性名，需要配置 `retrieval-query` 做映射。

3. **APOC 依赖**：三元组写入使用 `apoc.merge.relationship` 创建动态关系类型，必须确保 APOC 插件已安装且未被安全策略限制。

4. **LLM 成本控制**：三元组抽取是整个流程中最大的 LLM 调用开销。建议：
   - 对结构化文档（API 文档等）使用规则+模板预抽取，LLM 仅补充
   - 使用成本较低的模型（如 GPT-4o-mini / DeepSeek）做抽取
   - 对已抽取的 chunk 做缓存，避免重复抽取

5. **Spring Boot 4.x 特殊注意**：
   - Jackson 3 是默认 JSON 库，序列化行为有变化
   - 配置属性路径移除了 `.options` 段（如 `spring.ai.openai.chat.options.model` → `spring.ai.openai.chat.model`）
   - Java 21+ 虚拟线程可用于并行检索，显著提升并发性能

---

## 附录 A：Cypher 速查表

```cypher
// ==================== 节点操作 ====================

// 创建实体节点（幂等）
MERGE (e:Entity {name: "Spring Boot", type: "Framework"})
ON CREATE SET e.createdAt = datetime(), e.mentionCount = 1
ON MATCH SET e.mentionCount = e.mentionCount + 1
RETURN e;

// 创建带属性的关系（动态关系类型需要 APOC）
MATCH (a:Entity {name: "Rod Johnson"})
MATCH (b:Entity {name: "Spring框架"})
CALL apoc.merge.relationship(a, "CREATED",
    {confidence: 0.95, sourceDoc: "spring-intro.pdf"}, {}, b, {})
YIELD rel RETURN rel;

// ==================== 查询操作 ====================

// 全文搜索实体
CALL db.index.fulltext.queryNodes('entity_name_index', 'spring boot')
YIELD node, score
WHERE score > 0.5
RETURN node.name, node.type, score
ORDER BY score DESC LIMIT 10;

// 1跳邻居查询
MATCH (e:Entity {name: "Spring Boot"})-[r]-(neighbor:Entity)
RETURN e, r, neighbor;

// 多跳路径查询（最多3跳）
MATCH path = (e:Entity {name: "Spring Boot"})-[*1..3]->(related:Entity)
RETURN path LIMIT 20;

// 最短路径
MATCH path = shortestPath(
    (a:Entity {name: "Spring Boot"})-[*..5]-(b:Entity {name: "Tomcat"})
)
RETURN path;

// 反查提及实体的 Chunk
MATCH (e:Entity {name: "Spring Boot"})<-[:MENTIONS]-(c:Chunk)
RETURN c.id, c.text;

// ==================== 统计查询 ====================

// 统计各类型实体数量
MATCH (e:Entity)
RETURN e.type, count(e) AS count
ORDER BY count DESC;

// 统计各关系类型数量
MATCH ()-[r]->()
RETURN type(r), count(r) AS count
ORDER BY count DESC;

// 度数最高的实体（最核心的知识节点）
MATCH (e:Entity)-[r]-()
RETURN e.name, e.type, count(r) AS degree
ORDER BY degree DESC LIMIT 20;

// ==================== 维护操作 ====================

// 删除某个文档的所有数据
MATCH (d:Document {id: "doc_xxx"})-[:HAS_CHUNK]->(c:Chunk)
DETACH DELETE c
DELETE d;

// 清空所有数据（谨慎！）
MATCH (n) DETACH DELETE n;

// 删除低置信度关系
MATCH ()-[r]->() WHERE r.confidence < 0.3 DELETE r;
```

---

## 附录 B：常见问题排查

### B.1 向量检索返回空结果

**原因排查**：
1. 向量索引名不一致 → 检查 `application.yml` 与 Neo4j 中的 `CREATE VECTOR INDEX` 名称
2. 向量维度不匹配 → embedding 模型维度必须与索引 `vector.dimensions` 一致
3. Chunk 节点缺少 `text` 属性 → Spring AI 映射需要 `id` 和 `text` 属性

### B.2 三元组抽取质量低

**优化方向**：
1. 检查分块大小 → 太大（噪音多）或太小（关系断裂）都会影响质量
2. 调整提示词 → 增加 few-shot 示例，明确排除规则
3. 更换模型 → GPT-4o / Claude 等强模型抽取效果明显优于小模型
4. 添加后处理 → 用 `EntityMerger` 合并重复实体，过滤低置信度三元组

### B.3 图谱查询超时

**优化方向**：
1. 限制遍历深度 → `*1..3` 而非 `*1..`
2. 添加关系过滤 → `WHERE rel.confidence > 0.5`
3. 使用 APOC 路径扩展 → `apoc.path.expandConfig` 支持更精细的过滤
4. 增加 `LIMIT` → 防止返回过多路径
5. 增大 Neo4j 页面缓存 → `NEO4J_dbms_memory_pagecache_size`

### B.4 Spring Boot 4.x 兼容性问题

| 问题 | 解决方案 |
|------|---------|
| `spring-boot-starter-data-neo4j` 找不到 | Spring Boot 4.x 中更名为 `spring-boot-starter-neo4j` |
| Jackson 3 序列化行为变化 | 检查 `@JsonProperty` / `@JsonCreator` 注解是否兼容 |
| 配置属性 `.options` 段不识别 | 移除 `.options`，如 `spring.ai.openai.chat.model` 而非 `spring.ai.openai.chat.options.model` |
| Java 21 编译问题 | 确保使用 `java.version=21`，虚拟线程需要 `--enable-preview`（部分场景） |

---

> **文档版本**：v1.0
>
> **技术栈**：Spring Boot 4.0/4.1 + Spring AI 2.0 GA + Neo4j 5.x + Java 21+
>
> **最后更新**：2026-07-23
