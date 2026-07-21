<div align="center">

[![Java 21](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot 4.1](https://img.shields.io/badge/Spring_Boot-4.1.0-6DB33F?style=flat-square&logo=springboot&logoColor=white)](https://spring.io/)
[![Sa-Token](https://img.shields.io/badge/SaToken-1.45.0-00B4D2?style=flat-square)](https://sa-token.cc/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16+-4169E1?style=flat-square&logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Apache Tika 4](https://img.shields.io/badge/Tika-4.0-8B4513?style=flat-square)](https://tika.apache.org/)
[![License MIT](https://img.shields.io/badge/Licença-MIT-yellow?style=flat-square)](LICENSE)

</div>

<br>

<h1 align="center">Diting AI</h1>

<p align="center">
  <strong>Plataforma de Conhecimento Inteligente RAG + AI Agent baseada no RuoYi-Vue-Plus 6.0</strong>
</p>

<p align="center">
  Integrando gestão backend empresarial com geração aumentada por recuperação RAG · Cada resposta é baseada em evidências
</p>

<p align="center">
  <a href="#-apresentação">Apresentação</a> ·
  <a href="#-arquitetura">Arquitetura</a> ·
  <a href="#-destaques">Destaques</a> ·
  <a href="#-comparação-rag">Comparação RAG</a> ·
  <a href="#-requisitos">Requisitos</a> ·
  <a href="#-início-rápido">Início Rápido</a> ·
  <a href="#-configuração">Configuração</a> ·
  <a href="#-estrutura">Estrutura</a>
</p>

---

## 📖 Apresentação

**Diting AI** é a integração profunda do **RuoYi-Vue-Plus 6.0** com o **motor de conhecimento Diting RAG autodesenvolvido**:

| Fonte | Capacidades |
|----------|-----------|
| **RuoYi-Vue-Plus 6.0** | Backend empresarial: RBAC (Usuários/Papéis/Menus/Departamentos), Autenticação multi-dispositivo (JWT + Gestão de clientes), Permissões/Mascaramento/Criptografia de dados, Gerador de código, Gestão de arquivos OSS, Bloqueio distribuído/Idempotência, Agendamento de tarefas distribuídas (SnailJob), Mensageria unificada SSE/WebSocket, Fluxo de trabalho (Warm-Flow), Framework de permissões Sa-Token, Monitoramento Spring Boot Admin |
| **Diting RAG autodesenvolvido** | Base de conhecimento IA: Análise multi-formato (Tika 1000+ formatos), Upload fragmentado/Retomável, Pipeline ETL assíncrono (Análise→Fragmentação→Vetorização→Indexação), Busca híbrida (Semântica PGVector + Palavras-chave ES + Fusão RRF), Planejamento de consulta LLM + Avaliação de evidência 4 níveis, Assistente ReactAgent, Compressão de memória 3 níveis, Chat streaming SSE, Rastreabilidade de citações |

### Stack Tecnológico

| Camada | Tecnologia | Versão |
|------|------|------|
| **Linguagem** | Java | **21** |
| **Framework** | Spring Boot | **4.1.0** |
| **ORM** | MyBatis-Plus | 3.5.16 |
| **Auth** | Sa-Token (JWT) | 1.45.0 |
| **Banco de dados** | PostgreSQL + pgvector | 16+ |
| **Cache** | Redis + Redisson | 7+ / 4.6.1 |
| **Busca** | Elasticsearch | 8.x |
| **Armazenamento** | MinIO | Compatível S3 |
| **Chat IA** | Spring AI OpenAI (DeepSeek) | 2.0.0 |
| **Embedding IA** | Spring AI Ollama (bge-small-zh) | 2.0.0 |
| **Armazém vetorial** | PGVector (HNSW + COSINE) | 512-dim |
| **Análise docs** | Apache Tika 4.0 | 1000+ formatos |
| **Servidor Web** | Jetty (baseado em Netty) | — |
| **Ferramenta build** | Maven | 3.9+ |

---

## 🏗️ Arquitetura do Sistema

```mermaid
graph TB
    subgraph Frontend
        A[Vue 3 SPA<br/>Element Plus + Pinia]
    end
    subgraph Gateway
        B[Auth Sa-Token JWT<br/>Criptografia API RSA/AES<br/>Proteção XSS/Solicitações duplicadas]
    end
    subgraph Admin RuoYi
        C1[Gestão sistema<br/>Usuário/Papel/Menu/Departamento]
        C2[Monitoramento sistema<br/>Usuários online/Logs auditoria/Monitor serviços]
        C3[Ferramentas sistema<br/>Gerador código/Construtor formulários]
    end
    subgraph Motor Diting RAG autodesenvolvido
        D1[Colaboração grupal<br/>Convidar/Aprovar/Gestão membros]
        D2[Gestão documentos<br/>Upload fragmentado/Pipeline ETL]
        D3[Q&A Conhecimento<br/>Planejamento consulta/Busca híbrida/Avaliação evidência]
        D4[Assistente IA<br/>ReactAgent/Streaming SSE/Memória curto prazo]
    end
    subgraph Motores de dados e busca
        E1[(PostgreSQL + pgvector<br/>Índice vetorial HNSW)]
        E2[(Redis<br/>Cache/Bloqueio distribuído<br/>Roteamento mensagens SSE)]
        E3[(Elasticsearch<br/>Tokenizador IK<br/>Busca palavras-chave BM25)]
        E4[(MinIO<br/>Armazenamento objetos<br/>Persistência documentos)]
    end
    subgraph Camada modelos IA
        F1[DeepSeek<br/>Modelo Chat]
        F2[Ollama<br/>bge-small-zh-v1.5<br/>Modelo Embedding]
    end
    A --> B
    B --> C1 & C2 & C3 & D1 & D2 & D3 & D4
    D2 --> E4
    D2 -.->|Gatilho assíncrono Spring Event| D2
    D3 --> E1 & E3 & F1
    D4 --> D3 & F1
    D2 --> E1 & E3
    D2 --> F2
```

---

## 🔥 Destaques

### Capacidades empresariais RuoYi-Vue-Plus

<table>
<tr><td width="50%">

**🔐 Segurança e Autenticação**
- **JWT Token Duplo**: Access Token + Refresh Token (Cookie httpOnly + Rotação BD)
- **Criptografia híbrida RSA/AES**: Chave dinâmica por solicitação, proteção MITM
- **Permissões Sa-Token**: Expressões complexas (AND/OR), 2FA, HttpBasic
- **Permissões de dados**: Plugin MyBatis-Plus, interceptação transparente
- **Mascaramento + Criptografia**: Baseado em anotações, suporte AES/RSA/SM2/SM4
- **Proteção XSS** + **Filtragem anti-duplicata** + **Lista negra IP**

</td><td width="50%">

**🛠️ Funções de administração prontas para uso**
- **Gestão do sistema**: Usuários/Papéis/Menus/Departamentos/Cargos/Dicionários/Parâmetros/Avisos
- **Monitoramento do sistema**: Usuários online/Logs auditoria/Logs login/Monitor serviços/Cache
- **Ferramentas do sistema**: Gerador código multi-BD/Gestão arquivos OSS/Construtor formulários
- **Integração terceiros**: JustAuth (WeChat/QQ/DingTalk/GitHub, 15+ plataformas)
- **Mensageria**: Modo dual SSE/WebSocket, sincronização sessão distribuída
- **Fluxo de trabalho**: Motor aprovação Warm-Flow

</td></tr>
</table>

### Capacidades IA Diting RAG autodesenvolvido

<table>
<tr><td width="50%">

**🤖 Motor de conversação Agente IA**
- **ReactAgent**: "Pensar→Chamar ferramenta→Gerar resposta"
- **Modo dual**: CHAT / KB_SEARCH, comutação dinâmica na mesma sessão
- **Orquestração ferramentas**: O Agente decide autonomamente se chama a ferramenta de busca
- **Saída streaming SSE**: Push token por token, deduplicação delta + fallback
- **Memória curto prazo 3 níveis**: Memória sessão → Resumo compacto → Truncamento runtime

</td><td width="50%">

**🔍 Pipeline RAG completo**
- **Análise documentos**: Tika 4.0, 1000+ formatos (PDF/Word/Excel/PPT/HTML/RTF/EPUB...)
- **Pipeline ETL assíncrono**: Spring Event + @Async + @Retryable, automação 7 passos
- **Busca híbrida**: PGVector (semântica) + ES (palavras-chave), fusão RRF
- **Planejamento consulta**: LLM seleciona automaticamente DIRECT/REWRITE/DECOMPOSE
- **Avaliação evidência 4 níveis**: NONE→WEAK→PARTIAL→SUFFICIENT, rejeita desconhecido
- **Rastreabilidade citações**: Cada resposta inclui chunks fonte, nomes documentos, pontuações

</td></tr>
</table>

---

## 🆚 Comparação RAG e vantagens

| Dimensão | LangChain/LlamaIndex | Dify/FastGPT | Diting RAG autodesenvolvido |
|------|----------------------|----------------|-----------------|
| **Posicionamento** | Framework Python | Plataforma low-code | **Full-stack Java empresarial** |
| **Implantação** | Serviços auto-construídos | SaaS/Docker | **Integrado no admin RuoYi** |
| **Permissões** | Nenhuma/auto-construída | Workspace básico | **RBAC 3 níveis + Isolamento grupo + JWT token duplo** |
| **Formatos docs** | Plugins loader (10-50) | PDF/Word/MD (~10) | **Tika 4.0, 1000+ formatos** |
| **Estratégia busca** | Centrada em vetor | Vetor+Palavra-chave (básico) | **Planejamento LLM → Canal duplo → RRF → Cluster → Janela** |
| **Avaliação evidência** | Nenhuma/Pontuações | Nenhuma | **4 níveis (NONE→WEAK→PARTIAL→SUFFICIENT)** |
| **Conversa IA** | Cadeia manual | Fluxos predefinidos | **ReactAgent autônomo** |
| **Gestão contexto** | Truncamento manual | Janela fixa | **Compressão progressiva 3 níveis** |
| **Processamento assíncrono** | Celery/auto-construído | Fila integrada | **Spring Event + @Async + @Retryable** |
| **Observabilidade** | Nenhuma/necessita integração | Logging básico | **Spring Boot Admin + Auditoria + Estatísticas LLM** |
| **Segurança dados** | Nenhuma | Criptografia básica | **RSA/AES dinâmico + Mascaramento + Criptografia nível campo** |
| **Extensibilidade** | Plugins personalizados | Marketplace limitado | **22 módulos reutilizáveis** |

---

## 💻 Requisitos

| Componente | Versão | Obrigatório? | Notas |
|------|---------|:---:|------|
| **JDK** | 21 | ✅ | Records, Virtual Threads, ZGC |
| **Maven** | 3.9+ | ✅ | Ferramenta build |
| **PostgreSQL** | 16+ | ✅ | Extensão `pgvector` necessária |
| **Redis** | 6+ | ✅ | Cache/Bloqueio distribuído/Roteamento mensagens |
| **Elasticsearch** | 8.x | ✅ | Tokenizador chinês IK |
| **Ollama** | latest | ✅ | Modelo Embedding |
| **MinIO** | latest | ✅ | Armazenamento objetos |

---

## 🚀 Início Rápido

```bash
# PostgreSQL + pgvector
docker run -d --name postgres -p 5432:5432 \
  -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD=your_password \
  -e POSTGRES_DB=diting_ai pgvector/pgvector:pg16
# Redis
docker run -d --name redis -p 6379:6379 redis:7-alpine
# Elasticsearch + IK
docker run -d --name elasticsearch -p 9200:9200 -p 9300:9300 \
  -e "discovery.type=single-node" -e "xpack.security.enabled=false" \
  -e "ES_JAVA_OPTS=-Xms1g -Xmx1g" elasticsearch:8.17.4
docker exec -it elasticsearch bin/elasticsearch-plugin install \
  https://get.infini.cloud/elasticsearch/analysis-ik/8.17.4 && docker restart elasticsearch
# MinIO
docker run -d --name minio -p 9000:9000 -p 9001:9001 \
  -e MINIO_ROOT_USER=minioadmin -e MINIO_ROOT_PASSWORD=minioadmin \
  minio/minio server /data --console-address ":9001"
# Ollama
curl -fsSL https://ollama.com/install.sh | sh
ollama pull qllama/bge-small-zh-v1.5
# Inicializar BD
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/postgres_diting_vue.sql
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/postgres_diting_job.sql
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/rag_schema.sql
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/rag_menu.sql
# Iniciar
cd Diting_AI_Api && mvn clean compile -DskipTests && mvn -pl diting-admin spring-boot:run
```

**Conta padrão:** `admin` / `admin123` (Super Administrador)

## 🤝 Contribuir · 📄 Licença

PRs bem-vindos. Sob licença [MIT](LICENSE).

<p align="center"><sub>Made with ❤️ by the Diting team</sub></p>
