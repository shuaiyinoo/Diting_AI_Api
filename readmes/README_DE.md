<div align="center">

[![Java 21](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot 4.1](https://img.shields.io/badge/Spring_Boot-4.1.0-6DB33F?style=flat-square&logo=springboot&logoColor=white)](https://spring.io/)
[![Sa-Token](https://img.shields.io/badge/SaToken-1.45.0-00B4D2?style=flat-square)](https://sa-token.cc/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16+-4169E1?style=flat-square&logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Apache Tika 4](https://img.shields.io/badge/Tika-4.0-8B4513?style=flat-square)](https://tika.apache.org/)
[![License MIT](https://img.shields.io/badge/Lizenz-MIT-yellow?style=flat-square)](LICENSE)

</div>

<br>

<h1 align="center">Diting AI</h1>

<p align="center">
  <strong>Enterprise RAG + AI Agent intelligente Wissensplattform basierend auf RuoYi-Vue-Plus 6.0</strong>
</p>

<p align="center">
  Integration von Enterprise-Backend-Management mit RAG Retrieval-Augmented Generation · Jede Antwort ist evidenzbasiert
</p>

<p align="center">
  <a href="#-plattformübersicht">Übersicht</a> ·
  <a href="#-systemarchitektur">Architektur</a> ·
  <a href="#-kern-highlights">Highlights</a> ·
  <a href="#-rag-vergleich">RAG Vergleich</a> ·
  <a href="#-anforderungen">Anforderungen</a> ·
  <a href="#-schnellstart">Schnellstart</a> ·
  <a href="#-konfiguration">Konfiguration</a> ·
  <a href="#-projektstruktur">Struktur</a>
</p>

---

## 📖 Plattformübersicht

**Diting AI** ist die tiefe Integration von **RuoYi-Vue-Plus 6.0** mit der **selbstentwickelten Diting RAG Wissens-Engine**:

| Quelle | Fähigkeiten |
|----------|-----------|
| **RuoYi-Vue-Plus 6.0** | Enterprise-Backend: RBAC (Benutzer/Rollen/Menüs/Abteilungen), Multi-Device-Auth (JWT + Client-Management), Datenberechtigungen/Maskierung/Verschlüsselung, Code-Generator, OSS-Dateimanagement, Distributed Lock/Idempotenz, Verteiltes Job-Scheduling (SnailJob), SSE/WebSocket Unified Messaging, Workflow (Warm-Flow), Sa-Token Berechtigungsframework, Spring Boot Admin Monitoring |
| **Eigenentwickeltes Diting RAG** | AI-Wissensdatenbank: Multi-Format-Parsing (Tika 1000+ Formate), Chunked/Resumable Upload, ETL Async Pipeline (Parse→Chunk→Embed→Index), Hybride Suche (PGVector Semantik + ES Keyword + RRF Fusion), LLM Query Planning + 4-Level Evidence Assessment, ReactAgent Assistent, 3-Tier Short-Term Memory Compression, SSE Streaming Chat, Citation Tracing |

### Technologie-Stack

| Ebene | Technologie | Version |
|------|------|------|
| **Sprache** | Java | **21** |
| **Framework** | Spring Boot | **4.1.0** |
| **ORM** | MyBatis-Plus | 3.5.16 |
| **Auth** | Sa-Token (JWT) | 1.45.0 |
| **Datenbank** | PostgreSQL + pgvector | 16+ |
| **Cache** | Redis + Redisson | 7+ / 4.6.1 |
| **Suche** | Elasticsearch | 8.x |
| **Speicher** | MinIO | S3-kompatibel |
| **AI Chat** | Spring AI OpenAI (DeepSeek) | 2.0.0 |
| **AI Embedding** | Spring AI Ollama (bge-small-zh) | 2.0.0 |
| **Vektor-Speicher** | PGVector (HNSW + COSINE) | 512-dim |
| **Doc-Parsing** | Apache Tika 4.0 | 1000+ Formate |
| **Web-Server** | Jetty (Netty-basiert) | — |
| **Build-Tool** | Maven | 3.9+ |

---

## 🏗️ Systemarchitektur

```mermaid
graph TB
    subgraph Frontend
        A[Vue 3 SPA<br/>Element Plus + Pinia]
    end

    subgraph Gateway
        B[Sa-Token JWT Auth<br/>RSA/AES API-Verschlüsselung<br/>XSS/Duplicate-Request-Schutz]
    end

    subgraph RuoYi Admin
        C1[Systemverwaltung<br/>Benutzer/Rollen/Menüs/Abteilungen]
        C2[Systemüberwachung<br/>Online-Benutzer/Audit-Logs/Service-Monitor]
        C3[Systemwerkzeuge<br/>Code-Generator/Formular-Builder]
    end

    subgraph Eigenentwickelte Diting RAG Engine
        D1[Gruppen-Kollaboration<br/>Einladen/Genehmigen/Mitgliederverwaltung]
        D2[Dokumentenverwaltung<br/>Chunked Upload/ETL Pipeline]
        D3[Wissens-Q&A<br/>Query-Planung/Hybride Suche/Beweisbewertung]
        D4[AI-Assistent<br/>ReactAgent/SSE Streaming/Kurzzeitgedächtnis]
    end

    subgraph Daten & Suchmaschinen
        E1[(PostgreSQL + pgvector<br/>HNSW Vektor-Index)]
        E2[(Redis<br/>Cache/Distributed Lock<br/>SSE Nachrichten-Routing)]
        E3[(Elasticsearch<br/>IK Tokenizer<br/>BM25 Keyword-Suche)]
        E4[(MinIO<br/>Objektspeicher<br/>Dokumenten-Persistenz)]
    end

    subgraph AI-Modell-Schicht
        F1[DeepSeek<br/>Chat-Modell]
        F2[Ollama<br/>bge-small-zh-v1.5<br/>Embedding-Modell]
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

## 🔥 Kern-Highlights

### RuoYi-Vue-Plus Enterprise-Funktionen

<table>
<tr><td width="50%">

**🔐 Sicherheit & Authentifizierung**
- **JWT Dual Token**: Access Token + Refresh Token (httpOnly Cookie + DB Rotation)
- **RSA/AES Hybride Verschlüsselung**: Dynamischer Schlüssel pro Anfrage
- **Sa-Token Berechtigungen**: Komplexe Ausdrücke (AND/OR), 2FA, HttpBasic
- **Datenberechtigungen**: MyBatis-Plus Plugin transparente Interception
- **Datenmaskierung + Verschlüsselung**: Annotation-gesteuert, AES/RSA/SM2/SM4
- **XSS-Schutz** + **Duplicate-Request-Filterung** + **IP-Blacklist**

</td><td width="50%">

**🛠️ Out-of-the-Box Admin-Funktionen**
- **Systemverwaltung**: Benutzer/Rollen/Menüs/Abteilungen/Posten/Dicts/Parameter/Mitteilungen
- **Systemüberwachung**: Online-Benutzer/Audit-Logs/Login-Logs/Service/Cache-Monitor
- **Systemwerkzeuge**: Multi-DS Code-Generator/OSS-Dateimanagement/Formular-Builder
- **Drittanbieter-Integration**: JustAuth (WeChat/QQ/DingTalk/GitHub, 15+ Plattformen)
- **Messaging**: SSE/WebSocket Dual-Modus, verteilte Session-Synchronisation
- **Workflow**: Warm-Flow Genehmigungs-Engine

</td></tr>
</table>

### Eigenentwickelte Diting RAG AI-Funktionen

<table>
<tr><td width="50%">

**🤖 AI-Agent-Konversations-Engine**
- **ReactAgent** Graph-Engine: "Denken→Tool-Aufruf→Antwort generieren"
- **Dual-Modus-Umschaltung**: CHAT / KB_SEARCH, dynamisch innerhalb derselben Session
- **Tool-Orchestrierung**: Agent entscheidet autonom über Tool-Aufruf
- **SSE Streaming-Ausgabe**: Token-für-Token-Push, Delta-Dedup + Completion-Fallback
- **3-Tier Kurzzeitgedächtnis**: Session Memory → Compact Summary → Runtime Truncation

</td><td width="50%">

**🔍 Vollständige RAG-Pipeline**
- **Dokumenten-Parsing**: Tika 4.0, 1000+ Formate (PDF/Word/Excel/PPT/HTML/RTF/EPUB...)
- **ETL Async Pipeline**: Spring Event + @Async + @Retryable, 7-Schritt-Automatisierung
- **Hybride Suche**: PGVector (Semantik) + ES (Keyword), RRF Fusion
- **Query-Planung**: LLM wählt automatisch DIRECT/REWRITE/DECOMPOSE Strategie
- **4-Level Beweisbewertung**: NONE→WEAK→PARTIAL→SUFFICIENT, lehnt Unbekanntes ab
- **Zitatverfolgung**: Jede Antwort enthält Quell-Chunks, Dokumentnamen, Relevanz-Scores

</td></tr>
</table>

---

## 🆚 RAG Vergleich & Vorteile

| Dimension | LangChain/LlamaIndex | Dify/FastGPT | Eigenentwickeltes Diting RAG |
|------|----------------------|----------------|-----------------|
| **Positionierung** | Python Dev-Framework | Low-Code-Plattform | **Java Enterprise Full-Stack** |
| **Deployment** | Self-built erforderlich | SaaS/Docker | **In RuoYi Admin eingebettet** |
| **Berechtigungen** | Keine/Self-built | Basis-Workspace | **RBAC 3-Tier + Gruppen-Isolation + JWT Dual Token** |
| **Dokumentformate** | Loader-Plugins (10-50) | PDF/Word/MD (~10) | **Tika 4.0, 1000+ Formate** |
| **Suchstrategie** | Vektor-zentriert | Vektor+Keyword (basic) | **LLM Query Planning → Dual-Channel → RRF → Cluster → Window** |
| **Beweisbewertung** | Keine/Scores | Keine | **4-Level (NONE→WEAK→PARTIAL→SUFFICIENT)** |
| **KI-Konversation** | Manuelle Chain | Voreingestellte Flows | **ReactAgent autonom: Denken→Tool→Generieren** |
| **Kontext-Management** | Manuelles Truncation | Festes Fenster | **3-Tier progressive Kompression** |
| **Asynchrone Verarbeitung** | Celery/Self-built | Integrierte Queue | **Spring Event + @Async + @Retryable** |
| **Observability** | Keine/Integration nötig | Basis-Logging | **Spring Boot Admin + Audit + LLM-Statistiken** |
| **Datensicherheit** | Keine | Basis-Verschlüsselung | **RSA/AES dynamisch + Maskierung + Feld-Level-Verschlüsselung** |
| **Erweiterbarkeit** | Custom Plugins | Begrenzter Marketplace | **22 wiederverwendbare Module** |

### Sechs Kerninnovationen

#### 1. 🎯 LLM-gesteuerte Query-Planung

```
Benutzerfrage → LLM Intent-Analyse → Strategie automatisch wählen:
  ├─ DIRECT: Klare Frage, keine Zerlegung nötig
  ├─ REWRITE: Kontext erweitern, Suchbegriffe optimieren
  └─ DECOMPOSE: In 2-3 Teilfragen aufteilen, parallel suchen + aggregieren
```

#### 2. 🔍 Hybride Suche + RRF + Beweisverstärkung

```
Semantische Suche (PGVector HNSW + COSINE_DISTANCE) + Volltextsuche (ES IK + BM25)
    → RRF Fusion Ranking (k=60) → Cluster-Aggregation → Nachbarfenster-Erweiterung
```

#### 3. 📊 Vierstufige Beweisbewertung

| Stufe | Bedingung | Verhalten |
|------|------|------|
| **NONE** | Keine relevanten Dokumente | **Ablehnung** |
| **WEAK** | Nur schwach relevant | **Ablehnung** + Materialvorschlag |
| **PARTIAL** | Teilweise beantwortbar | **Selektive Antwort** |
| **SUFFICIENT** | Abdeckung > 80% | **Normale Generierung** + Zitate |

#### 4. 🧠 ReactAgent Autonome Entscheidungsarchitektur
#### 5. 💾 Dreistufiges Progressives Kurzzeitgedächtnis
#### 6. 🛡️ Enterprise-Sicherheit & Datenisolation

---

## 💻 Umgebungsanforderungen

| Komponente | Version | Erforderlich? | Hinweise |
|------|---------|:---:|------|
| **JDK** | 21 | ✅ | Records, Virtual Threads, ZGC |
| **Maven** | 3.9+ | ✅ | Build-Tool |
| **PostgreSQL** | 16+ | ✅ | `pgvector`-Erweiterung erforderlich |
| **Redis** | 6+ | ✅ | Cache/Distributed Lock/Message Routing |
| **Elasticsearch** | 8.x | ✅ | IK Chinesischer Tokenizer |
| **Ollama** | latest | ✅ | Embedding-Modell |
| **MinIO** | latest | ✅ | Objektspeicher |

---

## 🚀 Schnellstart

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

# Datenbank initialisieren
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/postgres_diting_vue.sql
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/postgres_diting_job.sql
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/rag_schema.sql
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/rag_menu.sql

# Starten
cd Diting_AI_Api
mvn clean compile -DskipTests
mvn -pl diting-admin spring-boot:run
# API-Dokumentation: http://localhost:9527/doc.html
```

**Standardkonto:** `admin` / `admin123` (Super-Administrator)

## 🤝 Mitwirken · 📄 Lizenz

PRs willkommen. [MIT](LICENSE)-Lizenz.

<p align="center"><sub>Made with ❤️ by the Diting team</sub></p>
