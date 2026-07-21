<div align="center">

[![Java 21](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot 4.1](https://img.shields.io/badge/Spring_Boot-4.1.0-6DB33F?style=flat-square&logo=springboot&logoColor=white)](https://spring.io/)
[![Sa-Token](https://img.shields.io/badge/SaToken-1.45.0-00B4D2?style=flat-square)](https://sa-token.cc/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16+-4169E1?style=flat-square&logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Apache Tika 4](https://img.shields.io/badge/Tika-4.0-8B4513?style=flat-square)](https://tika.apache.org/)
[![License MIT](https://img.shields.io/badge/License-MIT-yellow?style=flat-square)](LICENSE)

</div>

<br>

<h1 align="center">Diting AI</h1>

<p align="center">
  <strong>Enterprise RAG + AI Agent Intelligent Knowledge Platform based on RuoYi-Vue-Plus 6.0</strong>
</p>

<p align="center">
  Integrating enterprise backend management with RAG retrieval-augmented generation · Every answer is evidence-based
</p>

<p align="center">
  <a href="#-platform-overview">Overview</a> ·
  <a href="#-system-architecture">Architecture</a> ·
  <a href="#-core-highlights">Highlights</a> ·
  <a href="#-rag-comparison">RAG Comparison</a> ·
  <a href="#-requirements">Requirements</a> ·
  <a href="#-quick-start">Quick Start</a> ·
  <a href="#-configuration">Configuration</a> ·
  <a href="#-project-structure">Structure</a>
</p>

---

## 📖 Platform Overview

**Diting AI** is the deep integration of **RuoYi-Vue-Plus 6.0** with the **self-developed Diting RAG Knowledge Engine**, combining core capabilities from both frameworks:

| Source | Capabilities |
|----------|-----------|
| **RuoYi-Vue-Plus 6.0** | Enterprise backend: RBAC (Users/Roles/Menus/Departments), Multi-device Auth (JWT + Client Management), Data Permissions/Masking/Encryption, Code Generator, OSS File Management, Distributed Lock/Idempotency, Distributed Job Scheduling (SnailJob), SSE/WebSocket Unified Messaging, Workflow (Warm-Flow), Sa-Token Permission Framework, Spring Boot Admin Monitoring |
| **Self-developed Diting RAG** | AI Knowledge Base: Multi-format Parsing (Tika 1000+ formats), Chunked/Resumable Upload, ETL Async Pipeline (Parse→Chunk→Embed→Index), Hybrid Retrieval (PGVector Semantic + ES Keyword + RRF Fusion), LLM Query Planning + 4-Level Evidence Assessment, ReactAgent Assistant, 3-Tier Short-Term Memory Compression, SSE Streaming Chat, Citation Tracing |

### Technology Stack

| Layer | Technology | Version |
|------|------|------|
| **Language** | Java | **21** |
| **Framework** | Spring Boot | **4.1.0** |
| **ORM** | MyBatis-Plus | 3.5.16 |
| **Auth** | Sa-Token (JWT) | 1.45.0 |
| **Database** | PostgreSQL + pgvector | 16+ |
| **Cache** | Redis + Redisson | 7+ / 4.6.1 |
| **Search** | Elasticsearch | 8.x |
| **Storage** | MinIO | S3 Compatible |
| **AI Chat** | Spring AI OpenAI (DeepSeek) | 2.0.0 |
| **AI Embedding** | Spring AI Ollama (bge-small-zh) | 2.0.0 |
| **Vector Store** | PGVector (HNSW + COSINE) | 512-dim |
| **Doc Parsing** | Apache Tika 4.0 | 1000+ formats |
| **Web Server** | Jetty (Netty-based) | — |
| **Build Tool** | Maven | 3.9+ |

---

## 🏗️ System Architecture

```mermaid
graph TB
    subgraph Frontend
        A[Vue 3 SPA<br/>Element Plus + Pinia]
    end

    subgraph Gateway
        B[Sa-Token JWT Auth<br/>RSA/AES API Encryption<br/>XSS/Duplicate Request Protection]
    end

    subgraph RuoYi Admin
        C1[System Mgmt<br/>User/Role/Menu/Dept]
        C2[System Monitor<br/>Online Users/Audit Logs/Service Monitor]
        C3[System Tools<br/>Code Generator/Form Builder]
    end

    subgraph Self-Developed Diting RAG Engine
        D1[Group Collaboration<br/>Invite/Approve/Member Mgmt]
        D2[Document Mgmt<br/>Chunked Upload/ETL Pipeline]
        D3[Knowledge Q&A<br/>Query Planning/Hybrid Search/Evidence Assessment]
        D4[AI Assistant<br/>ReactAgent/SSE Streaming/Short-Term Memory]
    end

    subgraph Data & Search Engines
        E1[(PostgreSQL + pgvector<br/>HNSW Vector Index)]
        E2[(Redis<br/>Cache/Distributed Lock<br/>SSE Message Routing)]
        E3[(Elasticsearch<br/>IK Tokenizer<br/>BM25 Keyword Retrieval)]
        E4[(MinIO<br/>Object Storage<br/>Document Persistence)]
    end

    subgraph AI Model Layer
        F1[DeepSeek<br/>Chat Model]
        F2[Ollama<br/>bge-small-zh-v1.5<br/>Embedding Model]
    end

    A --> B
    B --> C1 & C2 & C3 & D1 & D2 & D3 & D4
    D2 --> E4
    D2 -.->|Spring Event Async Trigger| D2
    D3 --> E1 & E3 & F1
    D4 --> D3 & F1
    D2 --> E1 & E3
    D2 --> F2
```

---

## 🔥 Core Highlights

### RuoYi-Vue-Plus Enterprise Capabilities

<table>
<tr><td width="50%">

**🔐 Security & Authentication**
- **JWT Dual Token**: Access Token + Refresh Token (httpOnly Cookie + DB Rotation)
- **RSA/AES Hybrid Encryption**: Dynamic per-request key, MITM protection
- **Sa-Token Permissions**: Complex expressions (AND/OR), 2FA, HttpBasic
- **Data Permissions**: MyBatis-Plus plugin transparent interception
- **Data Masking + Encryption**: Annotation-driven, AES/RSA/SM2/SM4 support
- **XSS Protection** + **Duplicate Request Filtering** + **IP Blacklist**

</td><td width="50%">

**🛠️ Out-of-the-Box Admin Features**
- **System Management**: Users/Roles/Menus/Departments/Posts/Dicts/Params/Notices
- **System Monitoring**: Online Users/Audit Logs/Login Logs/Service/Cache Monitor
- **System Tools**: Multi-DS Code Generator/OSS File Management/Form Builder
- **3rd-Party Integration**: JustAuth (WeChat/QQ/DingTalk/GitHub, 15+ platforms)
- **Messaging**: SSE/WebSocket dual mode, distributed session sync
- **Workflow**: Warm-Flow approval engine (transfer/delegate/countersign/co-sign)

</td></tr>
</table>

### Self-Developed Diting RAG AI Capabilities

<table>
<tr><td width="50%">

**🤖 AI Agent Conversation Engine**
- **ReactAgent** Graph Engine: "Think→Tool Call→Generate Reply"
- **Dual Mode Switch**: CHAT / KB_SEARCH, dynamic within same session
- **Tool Orchestration**: Agent autonomously decides whether to invoke retrieval
- **SSE Streaming Output**: Token-by-token push, delta dedup + completion fallback
- **3-Tier Short-Term Memory**: Session Memory → Compact Summary → Runtime Truncation

</td><td width="50%">

**🔍 Full RAG Pipeline**
- **Document Parsing**: Tika 4.0, 1000+ formats (PDF/Word/Excel/PPT/HTML/RTF/EPUB...)
- **ETL Async Pipeline**: Spring Event + @Async + @Retryable, 7-step automation
- **Hybrid Retrieval**: PGVector (semantic) + ES (keyword), RRF fusion
- **Query Planning**: LLM auto-selects DIRECT/REWRITE/DECOMPOSE strategy
- **4-Level Evidence Assessment**: NONE→WEAK→PARTIAL→SUFFICIENT, rejects unknown
- **Citation Tracing**: Every answer includes source chunks, doc names, relevance scores

</td></tr>
</table>

---

## 🆚 RAG Comparison & Advantages

| Dimension | LangChain/LlamaIndex | Dify/FastGPT | Self-Developed Diting RAG |
|------|----------------------|----------------|-----------------|
| **Positioning** | Python dev framework/library | Low-code platform | **Java enterprise full-stack platform** |
| **Deployment** | Requires self-built services | SaaS/Docker containers | **Embedded in RuoYi admin, unified deployment** |
| **Permission System** | None/self-built | Basic workspace | **RBAC 3-tier roles + group data isolation + JWT dual tokens** |
| **Document Formats** | Loader plugins (10-50 types) | PDF/Word/Markdown (~10) | **Tika 4.0 unified parsing, 1000+ formats** |
| **Retrieval Strategy** | Vector-centric | Vector + keyword (basic) | **LLM Query Planning → Dual-Channel Parallel → RRF Fusion → Cluster Aggregation → Neighbor Window Extension** |
| **Evidence Assessment** | None/retrieval scores | None | **4-Level (NONE→WEAK→PARTIAL→SUFFICIENT), actively rejects unknowns** |
| **AI Conversation** | Manual Chain orchestration | Preset dialogue flows | **ReactAgent autonomous decision: Think→Tool Call→Generate** |
| **Context Management** | Manual truncation/summary | Fixed window | **3-Tier progressive compression** |
| **Async Processing** | Celery/self-built | Built-in queue | **Spring Event + @Async + @Retryable (3 retries with backoff)** |
| **Observability** | None/needs integration | Basic logging | **Spring Boot Admin + Audit Logs + LLM Usage Statistics** |
| **Data Security** | None | Basic encryption | **RSA/AES dynamic API encryption + masking + field-level encryption** |
| **Extensibility** | Custom plugins | Limited plugin marketplace | **22 reusable common modules (OSS/SMS/Email/Workflow/Distributed Lock/Job Scheduling)** |

### Six Core Advancements

#### 1. 🎯 LLM-Driven Query Planning Engine

While most solutions use raw questions or simple rewrites, Diting RAG pioneers **LLM Query Planning**:

```
User Question → LLM Intent Analysis → Auto-Select Strategy:
  ├─ DIRECT: Clear question, no decomposition needed
  ├─ REWRITE: Expand context, optimize search keywords
  └─ DECOMPOSE: Split into 2-3 sub-questions, parallel retrieval + aggregation
```

#### 2. 🔍 Hybrid Retrieval + RRF + Evidence Enhancement

```
Semantic Retrieval (PGVector HNSW + COSINE_DISTANCE)
        +
Full-Text Retrieval (ES IK Tokenizer + BM25)
        ↓
   RRF Fusion Ranking (k=60, edge-case suppression)
        ↓
   Cluster Aggregation (adjacent chunks grouped by document)
        ↓
   Neighbor Window Extension (expand N chunks before/after for context)
```

#### 3. 📊 Four-Level Evidence Sufficiency Assessment

| Level | Condition | Behavior |
|------|------|------|
| **NONE** | No relevant documents | **Reject**: "No relevant information in knowledge base" |
| **WEAK** | Only weakly relevant docs (score < threshold) | **Reject** + suggest adding more materials |
| **PARTIAL** | Some sub-questions answered, some not | **Selective answer**: answer evidenced parts, flag unanswered |
| **SUFFICIENT** | Coverage > 80% | **Normal generation** + citation tracing |

#### 4. 🧠 ReactAgent Autonomous Decision Architecture

```
[START] → Analyze Intent → Decision Node:
  ├─ KB_SEARCH: Invoke retrieval tool (max once per turn)
  └─ CHAT: Direct conversation, no retrieval
→ Inject Context (BEFORE_MODEL Hook: summary + memory + recent messages)
→ LLM Generate → SSE Stream Output
→ [AFTER_MODEL Hook] Update Memory → Return
```

#### 5. 💾 Three-Tier Progressive Short-Term Memory

```
L1 Session Memory (incremental LLM summary, preserves key facts/decisions)
    ↓ When L1 exceeds threshold
L2 Compact Summary (refined history, drops redundancy, keeps causal chain)
    ↓ When L1+L2 > 50000 tokens
L3 Runtime Truncation (discard oldest content, prioritize recent + summary fallback)
```

#### 6. 🛡️ Enterprise Security & Data Isolation

- **Group-Level Data Isolation**: `groupId` filters across vector search (PGVector WHERE) and keyword search (ES filter)
- **API Encryption**: RSA/AES dynamic keys, unique per request
- **Field-Level Encryption**: AES/RSA/SM2/SM4, annotation-driven zero intrusion
- **Full Audit Trail**: AOP operation logging, traceable create/delete/approve actions

---

## 💻 Environment Requirements

| Component | Version | Required? | Notes |
|------|---------|:---:|------|
| **JDK** | 21 | ✅ | Records, Virtual Threads, ZGC |
| **Maven** | 3.9+ | ✅ | Build tool |
| **PostgreSQL** | 16+ | ✅ | Requires `pgvector` extension |
| **Redis** | 6+ | ✅ | Cache/Distributed Lock/Message Routing |
| **Elasticsearch** | 8.x | ✅ | IK Chinese tokenizer |
| **Ollama** | latest | ✅ | Embedding model |
| **MinIO** | latest | ✅ | Object storage (document persistence) |

---

## 🚀 Quick Start

### Step 1: Install External Dependencies

#### 1.1 PostgreSQL + pgvector

```bash
# Option 1: Docker (recommended)
docker run -d --name postgres \
  -p 5432:5432 \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=your_password \
  -e POSTGRES_DB=diting_ai \
  pgvector/pgvector:pg16

# Option 2: Existing PostgreSQL, install extension manually
psql -h localhost -U postgres -d diting_ai -c "CREATE EXTENSION IF NOT EXISTS vector;"
```

#### 1.2 Redis

```bash
docker run -d --name redis -p 6379:6379 redis:7-alpine
```

#### 1.3 Elasticsearch + IK Tokenizer

```bash
docker run -d --name elasticsearch \
  -p 9200:9200 -p 9300:9300 \
  -e "discovery.type=single-node" \
  -e "xpack.security.enabled=false" \
  -e "ES_JAVA_OPTS=-Xms1g -Xmx1g" \
  elasticsearch:8.17.4

docker exec -it elasticsearch bin/elasticsearch-plugin install \
  https://get.infini.cloud/elasticsearch/analysis-ik/8.17.4
docker restart elasticsearch
```

#### 1.4 MinIO

```bash
docker run -d --name minio \
  -p 9000:9000 -p 9001:9001 \
  -e MINIO_ROOT_USER=minioadmin \
  -e MINIO_ROOT_PASSWORD=minioadmin \
  minio/minio server /data --console-address ":9001"
```

#### 1.5 Ollama + Embedding Model

```bash
curl -fsSL https://ollama.com/install.sh | sh
ollama pull qllama/bge-small-zh-v1.5
ollama list
```

### Step 2: Initialize Database

```bash
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/postgres_diting_vue.sql
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/postgres_diting_job.sql
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/rag_schema.sql
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/rag_menu.sql
```

### Step 3: Configure Environment Variables

```properties
DB_HOST=localhost
DB_PORT=5432
DB_NAME=diting_ai
DB_USERNAME=postgres
DB_PASSWORD=your_password
REDIS_HOST=localhost
REDIS_PORT=6379
AI_OPENAI_API_KEY=sk-your-deepseek-api-key
AI_OPENAI_BASE-URL=https://api.deepseek.com
AI_CHAT_MODEL=deepseek-v4-flash
AI_OLLAMA_BASE-URL=http://localhost:11434
AI_EMBEDDING_MODEL=qllama/bge-small-zh-v1.5
MINIO_ENDPOINT=http://localhost:9000
MINIO_ACCESS_KEY=minioadmin
MINIO_SECRET_KEY=minioadmin
MINIO_BUCKET=argus-rag-documents
ES_HOST=localhost
ES_PORT=9200
```

### Step 4: Start Backend

```bash
java -version  # Must be JDK 21
cd Diting_AI_Api
mvn clean compile -DskipTests
mvn -pl diting-admin spring-boot:run
# API docs: http://localhost:9527/doc.html
```

### Step 5: Default Account

| Username | Password | Role |
|------|-----|------|
| `admin` | `admin123` | Super Administrator |

---

## ⚙️ Configuration Details

Configuration file: `diting-admin/src/main/resources/application.yml`

**Server & Profile:**
```yaml
server:
  port: 9527
spring:
  application:
    name: Diting-Api
  profiles:
    active: dev
```

**Database & ORM:**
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
      id-type: ASSIGN_ID        # Snowflake ID
  enableLogicDelete: true
```

**Auth & Security:**
```yaml
sa-token:
  token-name: Authorization
  is-concurrent: true
  is-share: false
  jwt-secret-key: abcdefghijklmnopqrstuvwxyz

security:
  excludes:
    - /*.html
    - /*/api-docs/**
    - /snail-chat/**
    - /rag/**                  # RAG SSE streaming endpoints
  crypto:
    enabled: true              # RSA + AES
```

**AI Models:**
```yaml
spring:
  ai:
    model:
      chat: openai             # DeepSeek via OpenAI-compatible API
      embedding: ollama        # Local Ollama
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

**MinIO Storage:**
```yaml
storage:
  minio:
    endpoint: ${MINIO_ENDPOINT:http://localhost:9000}
    access-key: ${MINIO_ACCESS_KEY:minioadmin}
    secret-key: ${MINIO_SECRET_KEY:minioadmin}
    bucket: ${MINIO_BUCKET:argus-rag-documents}
```

**RAG Chunking:**
```yaml
ingestion:
  chunking:
    target-tokens: 500
    max-tokens: 800
    overlap-tokens: 80
```

---

## 📁 Project Structure

```
Diting_AI_Api/
├── diting-admin/                          # 🚀 Web service entry (port 9527)
│   ├── src/main/resources/
│   │   ├── application.yml                #    Main config (362 lines)
│   │   ├── application-dev.yml            #    Dev environment config
│   │   ├── logback-plus.xml               #    Logging config
│   │   └── i18n/                          #    Internationalization
│   └── Dockerfile
│
├── diting-common/                         # 🧩 Common modules (22 sub-modules)
│   ├── diting-common-core/                #    Core utilities
│   ├── diting-common-mybatis/             #    MyBatis-Plus wrapper
│   ├── diting-common-security/            #    Sa-Token security config
│   ├── diting-common-satoken/             #    JWT + login utilities
│   ├── diting-common-oss/                 #    S3 OSS storage
│   └── ...
│
├── diting-modules/                        # 📦 Business modules
│   ├── diting-system/                     #    System management
│   ├── diting-gen/                        #    Code generator
│   └── diting-job/                        #    Scheduled tasks
│
├── diting-extend/                         # 🔌 Extension modules
│   ├── diting-monitor-admin/              #    Spring Boot Admin
│   ├── diting-snailjob-server/            #    Job scheduling
│   └── diting-snailai-server/             #    SnailAI
│
├── diting-api/                            # 📡 API interface definitions
│
├── diting-ai/                             # 🤖 AI module
│   └── diting-rag/                        #    RAG knowledge engine
│       └── src/main/java/org/dromara/rag/
│           ├── group/                     #    Group collaboration
│           ├── document/                  #    Document management
│           ├── ingestion/                 #    ETL pipeline
│           ├── qa/                        #    Knowledge Q&A
│           ├── assistant/                 #    AI assistant
│           ├── engine/                    #    Infrastructure (ES/PGVector/MinIO)
│           └── metrics/                   #    LLM usage statistics
│
├── script/                                # 🛠️ Operations scripts
│   ├── sql/postgres/                      #    PostgreSQL DDL
│   ├── docker/                            #    Docker Compose
│   └── bin/                               #    Start/stop scripts
│
└── pom.xml                                # Root POM (6 sub-modules)
```

---

## 📡 API Overview

### RuoYi Admin APIs

| Prefix | Description |
|---------|------|
| `/system/**` | System management |
| `/monitor/**` | System monitoring |
| `/tool/**` | System tools |
| `/auth/**` | Authentication |

### Diting RAG AI APIs

| Group | Prefix | Description |
|------|---------|------|
| **Groups** | `/rag/groups` | Group management |
| **Documents** | `/rag/documents` | Document upload/preview/download |
| **Q&A** | `/rag/qa` | Knowledge base Q&A |
| **Assistant** | `/rag/assistant` | AI chat + SSE streaming |

---

## 🎯 RAG Workflow

```
File Upload (20+ formats: PDF/Word/Excel/PPT/HTML/MD/TXT...)
    │
    ▼
Chunked Upload to MinIO (resumable · fast-hash dedup · SHA-256)
    │
    ▼
Publish DocumentIngestionRequestedEvent (Spring Event)
    │
    ▼ (@Async trigger)
ETL Pipeline:
  ① Tika auto-detect format → extract plain text
  ② TextCleanup: remove control chars, normalize whitespace
  ③ StructureAwareChunkTransformer: split by headings/paragraphs/sentences (500/800/80 tokens)
  ④ ChunkService: batch insert chunks
  ⑤ PGVector: HNSW vector index (512-dim COSINE_DISTANCE)
  ⑥ Elasticsearch: IK tokenizer + BM25 keyword index
    │
    ▼
User Question → LLM Query Planning (DIRECT/REWRITE/DECOMPOSE)
    │
    ├── PGVector Semantic Search (COSINE_DISTANCE Top-K)
    ├── Elasticsearch Keyword Search (BM25 Top-K)
    ├── RRF Dual-Channel Fusion Ranking
    ├── Cluster Aggregation + Neighbor Window Extension
    └── 4-Level Evidence Assessment (NONE→WEAK→PARTIAL→SUFFICIENT)
    │
    ▼
LLM Generation + Citation Tracing (source doc, chunk, relevance score)
```

---

## 🐳 Docker Deployment

```bash
cd script/docker
docker compose up -d
```

---

## 🤝 Contributing

Pull Requests welcome. Before submitting:

- Code compiles: `mvn clean compile -DskipTests`
- Follow existing code style and naming conventions
- New features include JavaDoc/comments

---

## 📄 License

Licensed under [MIT](LICENSE).

---

<p align="center">
  <sub>Made with ❤️ by the Diting team</sub>
</p>
