<div align="center">

[![Java 21](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot 4.1](https://img.shields.io/badge/Spring_Boot-4.1.0-6DB33F?style=flat-square&logo=springboot&logoColor=white)](https://spring.io/)
[![Sa-Token](https://img.shields.io/badge/SaToken-1.45.0-00B4D2?style=flat-square)](https://sa-token.cc/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16+-4169E1?style=flat-square&logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Apache Tika 4](https://img.shields.io/badge/Tika-4.0-8B4513?style=flat-square)](https://tika.apache.org/)
[![License MIT](https://img.shields.io/badge/License-MIT-yellow?style=flat-square)](LICENSE)

</div>

<br>

<h1 align="center">谛听 Diting AI</h1>

<p align="center">
  <strong>基于 RuoYi-Vue-Plus 6.0 的 RAG + AI Agent 企业级智能知识平台</strong>
</p>

<p align="center">
  融合企业级后台管理框架与 RAG 检索增强生成技术 · 让每一次提问都有据可查
</p>

<p align="center">
  <a href="#-平台简介">平台简介</a> ·
  <a href="#-系统架构">系统架构</a> ·
  <a href="#-核心亮点">核心亮点</a> ·
  <a href="#-环境要求">环境要求</a> ·
  <a href="#-快速开始">快速开始</a> ·
  <a href="#-配置详解">配置详解</a> ·
  <a href="#-项目结构">项目结构</a>
</p>

---

## 📖 平台简介

**谛听 Diting AI** 是 **RuoYi-Vue-Plus 6.0** 与 **自研 Diting RAG 知识库引擎** 深度融合的产物，兼具两类框架的核心能力：

| 能力来源 | 提供的能力 |
|----------|-----------|
| **RuoYi-Vue-Plus 6.0** | 企业级后台管理：RBAC 权限（用户/角色/菜单/部门）、多终端认证（JWT + 客户端管理）、数据权限/脱敏/加解密、代码生成器、OSS 文件管理、分布式锁/幂等、分布式任务调度（SnailJob）、SSE/WebSocket 统一消息推送、工作流（Warm-Flow）、Sa-Token 权限框架、Spring Boot Admin 监控 |
| **自研 Diting RAG** | AI 知识库：多格式文档解析（Tika 1000+格式）、分片上传/断点续传、ETL 异步流水线（解析→切片→向量化→索引）、混合检索（PGVector 语义 + ES 关键词 + RRF 融合）、查询规划（LLM）+ 四级证据评估、ReactAgent 智能助手、短期记忆三级压缩、SSE 流式对话、引用溯源 |

### 技术栈一览

| 层次 | 技术 | 版本 |
|------|------|------|
| **语言** | Java | **21** |
| **框架** | Spring Boot | **4.1.0** |
| **ORM** | MyBatis-Plus | 3.5.16 |
| **认证** | Sa-Token (JWT) | 1.45.0 |
| **数据库** | PostgreSQL + pgvector | 16+ |
| **缓存** | Redis + Redisson | 7+ / 4.6.1 |
| **搜索引擎** | Elasticsearch | 8.x |
| **对象存储** | MinIO | S3 兼容 |
| **AI Chat** | Spring AI OpenAI（DeepSeek） | 2.0.0 |
| **AI Embedding** | Spring AI Ollama（bge-small-zh） | 2.0.0 |
| **向量存储** | PGVector (HNSW + COSINE) | 512维 |
| **文档解析** | Apache Tika 4.0 | 1000+ 格式 |
| **Web 容器** | Jetty（基于 Netty） | — |
| **构建工具** | Maven | 3.9+ |

---

## 🏗️ 系统架构

```mermaid
graph TB
    subgraph 前端层
        A[Vue 3 SPA<br/>Element Plus + Pinia]
    end

    subgraph 网关层
        B[Sa-Token JWT 认证<br/>RSA/AES 接口加密<br/>XSS/重复请求防护]
    end

    subgraph RuoYi 后台管理
        C1[系统管理<br/>用户/角色/菜单/部门]
        C2[系统监控<br/>在线用户/操作日志/服务监控]
        C3[系统工具<br/>代码生成/表单构建]
    end

    subgraph 自研 Diting RAG AI 引擎
        D1[群组协作<br/>邀请/审批/成员管理]
        D2[文档管理<br/>分片上传/ETL 流水线]
        D3[知识问答<br/>查询规划/混合检索/证据评估]
        D4[AI 助手<br/>ReactAgent/SSE 流式/短期记忆]
    end

    subgraph 数据与检索引擎
        E1[(PostgreSQL<br/>+ pgvector<br/>HNSW 向量索引)]
        E2[(Redis<br/>缓存/分布式锁<br/>SSE 消息路由)]
        E3[(Elasticsearch<br/>IK 分词器<br/>BM25 关键词检索)]
        E4[(MinIO<br/>对象存储<br/>文档持久化)]
    end

    subgraph AI 模型层
        F1[DeepSeek<br/>Chat 对话模型]
        F2[Ollama<br/>bge-small-zh-v1.5<br/>Embedding 模型]
    end

    A --> B
    B --> C1 & C2 & C3 & D1 & D2 & D3 & D4
    D2 --> E4
    D2 -.->|Spring Event 异步触发| D2
    D3 --> E1 & E3 & F1
    D4 --> D3 & F1
    D2 --> E1 & E3
    D2 --> F2
```

---

## 🔥 核心亮点

### 一、RuoYi-Vue-Plus 企业级能力

<table>
<tr><td width="50%">

**🔐 安全认证体系**
- **JWT 双令牌**：Access Token + Refresh Token（httpOnly Cookie + 数据库 Rotation）
- **RSA/AES 混合加密**：每次请求动态密钥，防中间人攻击
- **Sa-Token 权限**：支持 `AND`/`OR` 复杂权限表达式、二级认证、HttpBasic
- **数据权限**：MyBatis-Plus 插件无感拦截，多条件自定义过滤
- **数据脱敏 + 加解密**：注解驱动，支持 AES/RSA/SM2/SM4
- **XSS 防护** + **重复请求过滤** + **IP 黑名单**

</td><td width="50%">

**🛠️ 开箱即用的后台功能**
- **系统管理**：用户/角色/菜单/部门/岗位/字典/参数/通知公告
- **系统监控**：在线用户/操作日志/登录日志/服务监控/缓存监控
- **系统工具**：多数据源代码生成器/OSS 文件管理/表单构建
- **第三方集成**：JustAuth 三方登录（微信/QQ/钉钉/GitHub 等15+平台）
- **消息推送**：SSE/WebSocket 双模式，分布式会话同步
- **工作流**：Warm-Flow 审批引擎（转办/委派/加减签/会签/或签）

</td></tr>
</table>

### 二、自研 Diting RAG AI 能力

<table>
<tr><td width="50%">

**🤖 AI Agent 对话引擎**
- **ReactAgent** 图执行引擎："思考→工具调用→生成回复"
- **双模式切换**：CHAT（纯对话）/ KB_SEARCH（知识库检索），同会话动态切换
- **工具编排**：Agent 自主决定是否调用检索工具，每轮最多一次防浪费
- **SSE 流式输出**：模型回复逐字推送，Delta 去重 + 完成兜底
- **短期记忆三级压缩**：会话记忆 → 紧凑摘要 → 运行时截断，维持长对话

</td><td width="50%">

**🔍 RAG 全链路闭环**
- **文档解析**：Tika 4.0 支持 1000+ 格式（PDF/Word/Excel/PPT/HTML/RTF/EPUB 等）
- **ETL 异步流水线**：Spring Event + `@Async` + `@Retryable`，7 步全自动
- **混合检索**：PGVector（语义）+ ES（关键词），RRF 融合排序
- **查询规划**：LLM 自动判断 DIRECT/REWRITE/DECOMPOSE 策略
- **四级证据评估**：NONE→WEAK→PARTIAL→SUFFICIENT，不足时主动拒答
- **引用溯源**：每条回答附带引用片段、来源文档、相关性评分

</td></tr>
</table>

---

## 🆚 与市面 RAG 方案对比与先进性

### 横向对比

| 维度 | LangChain / LlamaIndex | Dify / FastGPT | 自研 Diting RAG |
|------|----------------------|----------------|-----------------|
| **定位** | Python 开发框架/库 | 低代码平台 | **Java 企业级全栈平台** |
| **部署形态** | 需自行搭建服务 | SaaS / Docker 容器 | **嵌入 RuoYi 后台，一体化部署** |
| **权限体系** | 无/需自建 | 基础工作空间 | **RBAC 三级角色 + 群组数据隔离 + JWT 双令牌** |
| **文档格式** | 依赖 loader 插件（10-50种） | PDF/Word/Markdown（约10种） | **Tika 4.0 统一解析，1000+ 格式** |
| **检索策略** | 向量检索为主 | 向量 + 关键词（基础融合） | **LLM 查询规划 → 双通道并行 → RRF 融合排序 → 类簇聚合 → 邻居窗口扩展** |
| **证据评估** | 无/检索分数 | 无 | **四级评估（NONE→WEAK→PARTIAL→SUFFICIENT），证据不足时主动拒答** |
| **AI 对话** | 需手动编排 Chain | 预设对话流 | **ReactAgent 自主决策：思考→工具调用→生成回复** |
| **上下文管理** | 手动截断/摘要 | 固定窗口 | **三级渐进压缩：会话记忆→紧凑摘要→运行时截断** |
| **异步处理** | Celery/需自建 | 内置队列 | **Spring Event + @Async + @Retryable（3次退避重试）** |
| **可观测性** | 无/需集成 | 基础日志 | **Spring Boot Admin + 操作日志 + LLM 用量统计** |
| **数据安全** | 无 | 基础加密 | **RSA/AES 动态接口加密 + 数据脱敏 + 字段级加解密（AES/RSA/SM2/SM4）** |
| **扩展性** | 自建插件 | 有限插件市场 | **22 个通用子模块（OSS/SMS/邮件/工作流/分布式锁/任务调度）直接复用** |

### 自研 Diting RAG 六大核心先进性

#### 1. 🎯 LLM 驱动的查询规划引擎

市面方案大多直接使用原始问题检索，或仅做简单改写。Diting RAG 首创 **LLM 查询规划**：

```
用户问题 → LLM 分析意图 → 自动选择策略：
  ├─ DIRECT（直接检索）：问题明确，无需拆分
  ├─ REWRITE（重写优化）：补全上下文，优化检索关键词
  └─ DECOMPOSE（拆解并行）：复杂问题拆为 2-3 个子问题，并行检索后汇总
```

每个子问题独立走完整的检索→评估流程，避免单一检索导致的信息遗漏。

#### 2. 🔍 混合检索 + RRF + 证据增强三层递进

市面方案的"混合检索"通常停留在向量+关键词的简单融合，Diting RAG 在此基础上增加两环：

```
向量语义检索（PGVector HNSW + COSINE_DISTANCE）
        +
关键词全文检索（ES IK 分词 + BM25）
        ↓
   RRF 融合排序（k=60，抑制极端值）
        ↓
   类簇聚合（相邻 chunk 按文档聚合）
        ↓
   邻居窗口扩展（前后各扩展 N 个 chunk 补充上下文）
```

类簇聚合解决"同一文档多个相关片段分散返回"的问题，邻居窗口扩展解决"chunk 边界截断关键信息"的问题。

#### 3. 📊 四级证据充分度评估

市面 RAG 方案无论检索质量如何都会强行生成回答，导致"一本正经地胡说八道"。Diting RAG 在 LLM 生成前增加门控评估：

| 级别 | 条件 | 行为 |
|------|------|------|
| **NONE** | 无任何相关文档 | **直接拒答**："抱歉，知识库中没有相关信息" |
| **WEAK** | 仅有弱相关文档（score < 阈值） | **拒答** + 提示补充更多素材 |
| **PARTIAL** | 部分问题可答，部分无覆盖 | **区分回答**：有据部分正常回答，无据部分标注 |
| **SUFFICIENT** | 覆盖率 > 80% | **正常生成** + 引用溯源 |

#### 4. 🧠 ReactAgent 自主决策对话架构

市面方案多为固定的 Chain 编排（检索→生成），Diting RAG 使用 Spring AI Alibaba ReactAgent 实现灵活的图执行：

```
[START] → 分析用户意图 → 决策节点：
  ├─ KB_SEARCH 模式：调用知识库检索工具（每轮最多一次，防止循环浪费）
  └─ CHAT 模式：直接对话，不检索
→ 注入上下文（BEFORE_MODEL Hook：compact summary + session memory + recent messages）
→ LLM 生成回复 → SSE 逐字推流
→ [AFTER_MODEL Hook] 更新记忆 → 返回
```

Agent 可自主决定每轮是否调用检索工具，避免非知识库问题被强行检索造成噪音。

#### 5. 💾 三级渐进式短期记忆压缩

市面方案常用固定窗口截断或简单摘要。Diting RAG 创新性地将记忆分为三层：

```
L1 会话记忆（增量 LLM 摘要，保留关键事实和决策）
    ↓ 当 L1 Token 超过阈值
L2 紧凑摘要（精炼历史压缩，丢弃冗余细节，保留因果链）
    ↓ 当 L1+L2 Token 超过 50000
L3 运行时截断（按照最近消息优先 + 摘要兜底的策略丢弃最早的内容）
```

相比固定窗口截断（可能丢失关键上下文），三级压缩在有限上下文窗口内最大化保留对话连贯性。

#### 6. 🛡️ 企业级安全与数据隔离

市面开源 RAG 方案普遍缺乏数据隔离。Diting RAG 依托 RuoYi 安全底座：

- **群组级数据隔离**：`groupId` 贯穿向量检索（PGVector WHERE 过滤）和关键词检索（ES filter），确保用户只能访问所属群组的知识库
- **接口加密**：RSA/AES 动态密钥，每次请求不同密钥，防止中间人窃取
- **字段级加解密**：支持 AES/RSA/SM2/SM4 多种算法，注解驱动零侵入
- **操作全程留痕**：AOP 操作日志，关键操作（创建/删除/审批）可追溯

---

## 💻 环境要求

| 组件 | 版本要求 | 必需？ | 说明 |
|------|---------|:---:|------|
| **JDK** | 21 | ✅ | Record 语法、虚拟线程、ZGC |
| **Maven** | 3.9+ | ✅ | 构建工具 |
| **PostgreSQL** | 16+ | ✅ | 需安装 `pgvector` 扩展 |
| **Redis** | 6+ | ✅ | 缓存/分布式锁/消息路由 |
| **Elasticsearch** | 8.x | ✅ | IK 中文分词器 |
| **Ollama** | latest | ✅ | Embedding 向量嵌入模型 |
| **MinIO** | latest | ✅ | 对象存储（文档持久化） |

---

## 🚀 快速开始

### 第一步：安装外部依赖

#### 1.1 PostgreSQL + pgvector 扩展

```bash
# 方式一：Docker 启动（推荐）
docker run -d --name postgres \
  -p 5432:5432 \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=your_password \
  -e POSTGRES_DB=diting_ai \
  pgvector/pgvector:pg16

# 方式二：已有 PostgreSQL，手动安装扩展
psql -h localhost -U postgres -d diting_ai -c "CREATE EXTENSION IF NOT EXISTS vector;"
```

#### 1.2 Redis

```bash
docker run -d --name redis \
  -p 6379:6379 \
  redis:7-alpine
```

#### 1.3 Elasticsearch + IK 分词器

```bash
# 启动 ES
docker run -d --name elasticsearch \
  -p 9200:9200 -p 9300:9300 \
  -e "discovery.type=single-node" \
  -e "xpack.security.enabled=false" \
  -e "ES_JAVA_OPTS=-Xms1g -Xmx1g" \
  elasticsearch:8.17.4

# 安装 IK 中文分词器（版本号需与 ES 一致）
docker exec -it elasticsearch bin/elasticsearch-plugin install \
  https://get.infini.cloud/elasticsearch/analysis-ik/8.17.4
docker restart elasticsearch
```

#### 1.4 MinIO 对象存储

```bash
docker run -d --name minio \
  -p 9000:9000 -p 9001:9001 \
  -e MINIO_ROOT_USER=minioadmin \
  -e MINIO_ROOT_PASSWORD=minioadmin \
  minio/minio server /data --console-address ":9001"

# 访问 http://localhost:9001 创建 Bucket，名称：argus-rag-documents
```

#### 1.5 Ollama + Embedding 模型

```bash
# macOS / Linux：直接安装
curl -fsSL https://ollama.com/install.sh | sh

# 拉取中文 Embedding 模型（512 维向量）
ollama pull qllama/bge-small-zh-v1.5

# 验证模型可用
ollama list
```

---

### 第二步：初始化数据库

按顺序执行 SQL 脚本：

```bash
# 1. 系统核心表（用户、角色、菜单、部门等）
psql -h localhost -U postgres -d diting_ai \
  -f script/sql/postgres/postgres_diting_vue.sql

# 2. 任务调度表（SnailJob）
psql -h localhost -U postgres -d diting_ai \
  -f script/sql/postgres/postgres_diting_job.sql

# 3. RAG 模块表（知识库、文档、向量、AI 助手等）
psql -h localhost -U postgres -d diting_ai \
  -f script/sql/postgres/rag_schema.sql

# 4. RAG 菜单权限初始化
psql -h localhost -U postgres -d diting_ai \
  -f script/sql/postgres/rag_menu.sql
```

> **注意**：SQL 脚本中已包含 `CREATE EXTENSION IF NOT EXISTS vector;` 和向量索引创建语句。如需排查，确认 pgvector 扩展已安装。

---

### 第三步：配置环境变量

关键配置通过**环境变量**管理，在 IDEA 中设置 Run Configuration 的 Environment Variables：

```properties
# ── 数据库 ──
DB_HOST=localhost
DB_PORT=5432
DB_NAME=diting_ai
DB_USERNAME=postgres
DB_PASSWORD=your_password

# ── Redis ──
REDIS_HOST=localhost
REDIS_PORT=6379
REDIS_PASSWORD=

# ── AI Chat 模型（DeepSeek） ──
AI_OPENAI_API_KEY=sk-your-deepseek-api-key
AI_OPENAI_BASE-URL=https://api.deepseek.com
AI_CHAT_MODEL=deepseek-v4-flash

# ── AI Embedding 模型（Ollama 本地） ──
AI_OLLAMA_BASE-URL=http://localhost:11434
AI_EMBEDDING_MODEL=qllama/bge-small-zh-v1.5

# ── MinIO 对象存储 ──
MINIO_ENDPOINT=http://localhost:9000
MINIO_ACCESS_KEY=minioadmin
MINIO_SECRET_KEY=minioadmin
MINIO_BUCKET=argus-rag-documents

# ── Elasticsearch ──
ES_HOST=localhost
ES_PORT=9200
```

---

### 第四步：启动后端

```bash
# 确认 JDK 21
java -version

# 进入项目根目录
cd Diting_AI_Api

# 编译
mvn clean compile -DskipTests

# 启动（默认 dev 环境，端口 9527）
mvn -pl diting-admin spring-boot:run

# 或直接运行 JAR
cd diting-admin
mvn clean package -DskipTests
java -jar target/diting-admin.jar --spring.profiles.active=dev
```

启动成功后访问：
- **API 文档（Knife4j）**：http://localhost:9527/doc.html
- **应用监控（Spring Boot Admin）**：需单独启动 `diting-monitor-admin` 模块

---

### 第五步：默认账户

| 项目 | 值 |
|------|-----|
| 用户名 | `admin` |
| 密码 | `admin123` |
| 角色 | 超级管理员 |

---

## ⚙️ 配置详解

项目配置文件位于 `diting-admin/src/main/resources/application.yml`（362行），下面按模块逐一说明：

### 1. 服务基础配置

```yaml
server:
  port: 9527                        # 服务端口
spring:
  application:
    name: Diting-Api                # 应用名称
  profiles:
    active: dev                     # 环境：local/dev/prod
```

### 2. 数据库 & ORM

```yaml
spring:
  datasource:
    driver-class-name: org.postgresql.Driver
    url: jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/${DB_NAME:diting_ai}
    username: ${DB_USERNAME:postgres}
    password: ${DB_PASSWORD:}

mybatis-plus:
  global-config:
    db-config:
      id-type: ASSIGN_ID           # 雪花算法主键
  enableLogicDelete: true           # 逻辑删除开启
```

> 支持 MySQL / Oracle / SQLServer / PostgreSQL 等多数据库，切换只需改 `driver-class-name` 和 `url`。

### 3. 认证与安全

```yaml
sa-token:
  token-name: Authorization         # Token 名称（Header）
  is-concurrent: true               # 允许同账号并发登录
  is-share: false                   # 多端不共享 Token
  jwt-secret-key: abcdefghijklmnopqrstuvwxyz  # JWT 签名密钥（生产环境务必修改）

security:
  excludes:                         # 排除鉴权的路径
    - /*.html
    - /*/api-docs/**
    - /snail-chat/**
    - /rag/**                       # RAG 模块 SSE 流式接口
  crypto:
    enabled: true                   # 接口加密（RSA + AES）
```

### 4. AI 模型配置

```yaml
spring:
  ai:
    model:
      chat: openai                  # 对话模型走 OpenAI 兼容接口
      embedding: ollama             # 向量嵌入走 Ollama
    openai:
      api-key: ${AI_OPENAI_API_KEY}
      base-url: ${AI_OPENAI_BASE-URL:https://api.deepseek.com}
      chat:
        model: ${AI_CHAT_MODEL:deepseek-v4-flash}
    ollama:
      base-url: ${AI_OLLAMA_BASE-URL:http://localhost:11434}
      embedding:
        model: ${AI_EMBEDDING_MODEL:qllama/bge-small-zh-v1.5}
```

> **Chat 模型**：使用 DeepSeek 的 OpenAI 兼容 API，也可切换为通义千问、GLM 等任意 OpenAI 兼容接口。  
> **Embedding 模型**：使用 Ollama 本地部署 `bge-small-zh-v1.5`（512 维中文优化），也可切换为 `nomic-embed-text` 等。

### 5. 对象存储（MinIO）

```yaml
storage:
  minio:
    endpoint: ${MINIO_ENDPOINT:http://localhost:9000}
    access-key: ${MINIO_ACCESS_KEY:minioadmin}
    secret-key: ${MINIO_SECRET_KEY:minioadmin}
    bucket: ${MINIO_BUCKET:argus-rag-documents}
```

> 三要素（endpoint/access-key/secret-key）全部配置后才启用 MinIO，缺一则使用占位实现并打印警告。

### 6. Elasticsearch

```yaml
easy-es:
  enable: false                     # Easy-Es 默认关闭
  address: ${ES_HOST:localhost}:${ES_PORT:9200}
```

> ES 直连使用 JDK HttpClient，无需额外依赖。RAG 模块在 `ElasticsearchConfig` 中单独管理连接。

### 7. RAG 分块配置

```yaml
ingestion:
  chunking:
    target-tokens: 500              # 目标分块 Token 数
    max-tokens: 800                 # 最大分块 Token 数
    overlap-tokens: 80              # 相邻分块重叠 Token 数
```

### 8. 其他关键配置

```yaml
# 分布式锁
lock4j:
  enable: false                     # 默认关闭，按需开启

# 任务调度
snail-job:
  enabled: false                    # 默认关闭

# 消息推送（SSE / WebSocket）
unified:
  push:
    protocol: sse                   # 默认 SSE 模式
    websocket:
      enabled: false

# 工作流
warm-flow:
  enabled: false

# 监控
spring:
  boot:
    admin:
      client:
        enabled: false              # Spring Boot Admin 客户端默认关闭
```

---

## 📁 项目结构

```
Diting_AI_Api/
├── diting-admin/                          # 🚀 Web 服务入口（9527 端口）
│   ├── src/main/resources/
│   │   ├── application.yml                #    主配置文件（362行）
│   │   ├── application-dev.yml            #    开发环境配置（275行）
│   │   ├── logback-plus.xml               #    日志配置
│   │   └── i18n/                          #    国际化资源
│   └── Dockerfile                         #    Docker 部署
│
├── diting-common/                         # 🧩 通用模块（22个子模块）
│   ├── diting-common-core/                #    核心工具类
│   ├── diting-common-mybatis/             #    MyBatis-Plus 封装
│   ├── diting-common-security/            #    Sa-Token 安全配置
│   ├── diting-common-satoken/             #    JWT + 登录工具
│   ├── diting-common-oss/                 #    S3 OSS 对象存储
│   ├── diting-common-web/                 #    Web 层通用组件
│   ├── diting-common-log/                 #    操作日志
│   ├── diting-common-excel/               #    Excel 导入导出
│   ├── diting-common-encrypt/             #    数据加解密
│   ├── diting-common-sensitive/           #    数据脱敏
│   ├── diting-common-job/                 #    任务调度
│   └── ...                                #    （共22个）
│
├── diting-modules/                        # 📦 业务模块
│   ├── diting-system/                     #    系统管理（用户/角色/菜单）
│   ├── diting-gen/                        #    代码生成器
│   └── diting-job/                        #    定时任务
│
├── diting-extend/                         # 🔌 扩展模块
│   ├── diting-monitor-admin/              #    Spring Boot Admin 监控中心
│   ├── diting-snailjob-server/            #    SnailJob 任务调度服务
│   └── diting-snailai-server/             #    SnailAI 服务
│
├── diting-api/                            # 📡 API 接口定义
│   └── src/main/java/org/dromara/system/api/
│       ├── model/LoginUser.java           #    登录用户模型
│       └── RemoteUserService.java         #    远程用户服务
│
├── diting-ai/                             # 🤖 AI 模块
│   └── diting-rag/                        #    RAG 知识库引擎
│       └── src/main/java/org/dromara/rag/
│           ├── auth/                      #    认证授权
│           ├── group/                     #    群组协作（邀请/审批/角色）
│           │   ├── controller/            #        群组管理 API
│           │   ├── service/               #        业务逻辑
│           │   ├── mapper/                #        数据访问
│           │   └── model/                 #        DTO/VO/Entity
│           ├── document/                  #    文档管理（分片上传/预览/下载）
│           ├── ingestion/                 #    ETL 流水线（解析/切片/向量化/索引）
│           │   └── service/pipeline/
│           │       ├── reader/            #        MinIO 文档读取
│           │       ├── parser/            #        Tika 统一解析器
│           │       └── transformer/       #        文本清洗 + 结构感知切片
│           ├── qa/                        #    知识库问答
│           │   └── rag/                   #        查询规划/RRF 融合/证据评估
│           ├── assistant/                 #    AI 助手
│           │   ├── agent/                 #        ReactAgent + 检索工具
│           │   ├── memory/                #        三级短期记忆压缩
│           │   └── service/               #        对话编排 + 会话管理
│           ├── engine/                    #    基础设施
│           │   └── storage/               #        MinIO 对象存储服务
│           └── metrics/                   #    LLM 用量统计
│
├── script/                                # 🛠️ 运维脚本
│   ├── sql/
│   │   ├── postgres/                      #    PostgreSQL DDL
│   │   │   ├── postgres_diting_vue.sql    #        系统核心表
│   │   │   ├── postgres_diting_job.sql    #        任务调度表
│   │   │   ├── rag_schema.sql             #        RAG 模块表
│   │   │   └── rag_menu.sql               #        RAG 菜单初始化
│   │   └── mysql/                         #    MySQL DDL（备选）
│   ├── docker/
│   │   ├── docker-compose.yml             #    全套 Docker 编排
│   │   ├── database.yml                   #    多数据库测试环境
│   │   └── nginx/                         #    Nginx 配置
│   └── bin/                               #    启停脚本
│
└── pom.xml                                # 根 POM（6 个子模块）
```

---

## 📡 API 概览

### RuoYi 后台管理 API

| 路径前缀 | 说明 |
|---------|------|
| `/system/**` | 系统管理（用户/角色/菜单/部门/岗位/字典/参数/通知） |
| `/monitor/**` | 系统监控（在线用户/操作日志/登录日志/缓存/服务） |
| `/tool/**` | 系统工具（代码生成/OSS 文件） |
| `/auth/**` | 认证（登录/注册/登出/刷新 Token/客户端管理） |

### 自研 Diting RAG AI API

| 分组 | 路径前缀 | 说明 |
|------|---------|------|
| **群组协作** | `/rag/groups` | 创建群组/邀请/审批/成员管理 |
| **文档管理** | `/rag/documents` | 分片上传/预览/下载/软删除 |
| **知识库问答** | `/rag/qa` | 提问获取 AI 回答 + 引用溯源 |
| **AI 助手** | `/rag/assistant` | 会话管理/同步聊天/SSE 流式对话 |

---

## 🎯 RAG 工作流

```
用户上传文件（PDF/Word/Excel/PPT/HTML/MD/TXT 等 20+ 格式）
    │
    ▼
分片上传至 MinIO（断点续传 · 秒传检测 · SHA-256 校验）
    │
    ▼
发布 DocumentIngestionRequestedEvent（Spring Event）
    │
    ▼ (@Async 异步触发)
ETL 流水线：
  ① Tika 自动识别格式并提取纯文本
  ② TextCleanup：去控制字符、压缩空白
  ③ StructureAwareChunkTransformer：按标题/段落/句子边界切片（500/800/80 tokens）
  ④ ChunkService：切片批量入库
  ⑤ PGVector：HNSW 向量索引（512维 COSINE_DISTANCE）
  ⑥ Elasticsearch：IK 分词 + BM25 关键词索引
    │
    ▼
用户提问 → LLM 查询规划（DIRECT/REWRITE/DECOMPOSE）
    │
    ├── PGVector 语义检索（COSINE_DISTANCE Top-K）
    ├── Elasticsearch 关键词检索（BM25 Top-K）
    ├── RRF（Reciprocal Rank Fusion）双通道融合排序
    ├── 类簇聚合 + 邻居窗口扩展（补充上下文）
    └── 四级证据评估（NONE→WEAK→PARTIAL→SUFFICIENT）
    │
    ▼
LLM 生成回答 + 引用溯源（来源文档、片段、相关性评分）
```

---

## 🐳 Docker 一键部署

```bash
cd script/docker

# 启动全套基础设施（PostgreSQL + Redis + MinIO + Nginx + 后端集群）
docker compose up -d

# 查看服务状态
docker compose ps

# 停止全部服务
docker compose down
```

Docker Compose 编排的服务：
- **MySQL**（备选）、**Redis**、**MinIO**
- **Nginx**：反向代理 `/prod-api/` 到后端集群
- **ruoyi-server** × 2：后端集群（8080/8081）
- **ruoyi-monitor-admin**：监控中心（9090）
- **ruoyi-snailjob-server**：任务调度（8800）
- **ruoyi-snailai-server**：SnailAI（8900）

---

## 🤝 贡献

欢迎提交 Issue 和 Pull Request。提交前请确保：

- 代码通过编译（`mvn clean compile -DskipTests`）
- 遵循项目现有代码风格和命名规范
- 新增功能包含相应的 JavaDoc 或注释

---

## 📄 License

本项目采用 [MIT](LICENSE) 开源协议。

---

<p align="center">
  <sub>Made with ❤️ by the Diting team · 谛听万物，智答未来</sub>
</p>
