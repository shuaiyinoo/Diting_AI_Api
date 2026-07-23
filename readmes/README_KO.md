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
  <strong>RuoYi-Vue-Plus 6.0 기반 RAG + AI Agent 엔터프라이즈 지능형 지식 플랫폼</strong>
</p>

<p align="center">
  엔터프라이즈 백엔드 관리 프레임워크와 RAG 검색 증강 생성 기술의 융합 · 모든 질문에 근거를 제공합니다
</p>

<p align="center">
  <a href="#-플랫폼-개요">개요</a> ·
  <a href="#-시스템-아키텍처">아키텍처</a> ·
  <a href="#-핵심-하이라이트">하이라이트</a> ·
  <a href="#-rag-비교">RAG 비교</a> ·
  <a href="#-환경-요구사항">요구사항</a> ·
  <a href="#-빠른-시작">빠른 시작</a> ·
  <a href="#-설정-상세">설정</a> ·
  <a href="#-프로젝트-구조">구조</a>
</p>

---

## 📖 플랫폼 개요

**Diting AI**는 **RuoYi-Vue-Plus 6.0**과 **자체 개발 Diting RAG 지식 엔진**의 깊은 통합으로, 두 프레임워크의 핵심 기능을 결합했습니다:

| 기능 소스 | 제공 기능 |
|----------|-----------|
| **RuoYi-Vue-Plus 6.0** | 엔터프라이즈 백엔드 관리: RBAC 권한(사용자/역할/메뉴/부서), 멀티 디바이스 인증(JWT + 클라이언트 관리), 데이터 권한/마스킹/암호화, 코드 생성기, OSS 파일 관리, 분산 잠금/멱등성, 분산 작업 스케줄링(SnailJob), SSE/WebSocket 통합 메시징, 워크플로우(Warm-Flow), Sa-Token 권한 프레임워크, Spring Boot Admin 모니터링 |
| **자체 개발 Diting RAG** | AI 지식 베이스: 다중 형식 문서 파싱(Tika 1000+ 형식), 청크 업로드/재개 가능 업로드, ETL 비동기 파이프라인(파싱→청크→벡터화→인덱싱), 하이브리드 검색(PGVector 의미 + ES 키워드 + RRF 융합), LLM 쿼리 계획 + 4단계 증거 평가, ReactAgent 어시스턴트, 3단계 단기 기억 압축, SSE 스트리밍 채팅, 인용 추적 |

### 기술 스택

| 계층 | 기술 | 버전 |
|------|------|------|
| **언어** | Java | **21** |
| **프레임워크** | Spring Boot | **4.1.0** |
| **ORM** | MyBatis-Plus | 3.5.16 |
| **인증** | Sa-Token (JWT) | 1.45.0 |
| **데이터베이스** | PostgreSQL + pgvector | 16+ |
| **캐시** | Redis + Redisson | 7+ / 4.6.1 |
| **검색 엔진** | Elasticsearch | 8.x |
| **스토리지** | MinIO | S3 호환 |
| **AI 채팅** | Spring AI OpenAI (DeepSeek) | 2.0.0 |
| **AI 임베딩** | Spring AI Ollama (bge-small-zh) | 2.0.0 |
| **벡터 스토어** | PGVector (HNSW + COSINE) | 512차원 |
| **문서 파싱** | Apache Tika 4.0 | 1000+ 형식 |
| **웹 서버** | Jetty (Netty 기반) | — |
| **빌드 도구** | Maven | 3.9+ |

---

## 🏗️ 시스템 아키텍처

```mermaid
graph TB
    subgraph Frontend
        A[Vue 3 SPA<br/>Element Plus + Pinia]
    end

    subgraph Gateway
        B[Sa-Token JWT 인증<br/>RSA/AES API 암호화<br/>XSS/중복 요청 방지]
    end

    subgraph RuoYi 관리자
        C1[시스템 관리<br/>사용자/역할/메뉴/부서]
        C2[시스템 모니터링<br/>온라인 사용자/감사 로그/서비스 모니터]
        C3[시스템 도구<br/>코드 생성기/폼 빌더]
    end

    subgraph 자체 개발 Diting RAG 엔진
        D1[그룹 협업<br/>초대/승인/멤버 관리]
        D2[문서 관리<br/>청크 업로드/ETL 파이프라인]
        D3[지식 Q&A<br/>쿼리 계획/하이브리드 검색/증거 평가]
        D4[AI 어시스턴트<br/>ReactAgent/SSE 스트리밍/단기 기억]
    end

    subgraph 데이터 및 검색 엔진
        E1[(PostgreSQL + pgvector<br/>HNSW 벡터 인덱스)]
        E2[(Redis<br/>캐시/분산 잠금<br/>SSE 메시지 라우팅)]
        E3[(Elasticsearch<br/>IK 토크나이저<br/>BM25 키워드 검색)]
        E4[(MinIO<br/>객체 스토리지<br/>문서 영속성)]
    end

    subgraph AI 모델 계층
        F1[DeepSeek<br/>채팅 모델]
        F2[Ollama<br/>bge-small-zh-v1.5<br/>임베딩 모델]
    end

    A --> B
    B --> C1 & C2 & C3 & D1 & D2 & D3 & D4
    D2 --> E4
    D2 -.->|Spring Event 비동기 트리거| D2
    D3 --> E1 & E3 & F1
    D4 --> D3 & F1
    D2 --> E1 & E3
    D2 --> F2
```

---

## 🔥 핵심 하이라이트

### RuoYi-Vue-Plus 엔터프라이즈 기능

<table>
<tr><td width="50%">

**🔐 보안 및 인증**
- **JWT 듀얼 토큰**: 액세스 토큰 + 리프레시 토큰 (httpOnly 쿠키 + DB 로테이션)
- **RSA/AES 하이브리드 암호화**: 요청별 동적 키, 중간자 공격 방지
- **Sa-Token 권한**: 복잡한 표현식(AND/OR), 2FA, HttpBasic
- **데이터 권한**: MyBatis-Plus 플러그인 투명 인터셉션
- **데이터 마스킹 + 암호화**: 어노테이션 기반, AES/RSA/SM2/SM4 지원
- **XSS 보호** + **중복 요청 필터링** + **IP 블랙리스트**

</td><td width="50%">

**🛠️ 즉시 사용 가능한 관리자 기능**
- **시스템 관리**: 사용자/역할/메뉴/부서/직위/사전/매개변수/공지사항
- **시스템 모니터링**: 온라인 사용자/감사 로그/로그인 로그/서비스/캐시 모니터
- **시스템 도구**: 멀티 DS 코드 생성기/OSS 파일 관리/폼 빌더
- **타사 통합**: JustAuth (WeChat/QQ/DingTalk/GitHub, 15+ 플랫폼)
- **메시징**: SSE/WebSocket 듀얼 모드, 분산 세션 동기화
- **워크플로우**: Warm-Flow 승인 엔진 (전달/위임/병렬 서명/공동 서명)

</td></tr>
</table>

### 자체 개발 Diting RAG AI 기능

<table>
<tr><td width="50%">

**🤖 AI 에이전트 대화 엔진**
- **ReactAgent** 그래프 엔진: "생각→도구 호출→응답 생성"
- **듀얼 모드 전환**: CHAT / KB_SEARCH, 동일 세션 내 동적 전환
- **도구 오케스트레이션**: 에이전트가 자율적으로 검색 도구 호출 여부 결정
- **SSE 스트리밍 출력**: 토큰 단위 푸시, 델타 중복 제거 + 완료 폴백
- **3단계 단기 기억**: 세션 기억 → 압축 요약 → 런타임 잘라내기

</td><td width="50%">

**🔍 RAG 전체 파이프라인**
- **문서 파싱**: Tika 4.0, 1000+ 형식 (PDF/Word/Excel/PPT/HTML/RTF/EPUB...)
- **ETL 비동기 파이프라인**: Spring Event + @Async + @Retryable, 7단계 자동화
- **하이브리드 검색**: PGVector (의미) + ES (키워드), RRF 융합
- **쿼리 계획**: LLM이 DIRECT/REWRITE/DECOMPOSE 전략 자동 선택
- **4단계 증거 평가**: NONE→WEAK→PARTIAL→SUFFICIENT, 알 수 없는 경우 거부
- **인용 추적**: 모든 응답에 소스 청크, 문서명, 관련성 점수 포함

</td></tr>
</table>

---

## 🆚 RAG 비교 및 장점

| 차원 | LangChain/LlamaIndex | Dify/FastGPT | 자체 개발 Diting RAG |
|------|----------------------|----------------|-----------------|
| **포지셔닝** | Python 개발 프레임워크/라이브러리 | 로우코드 플랫폼 | **Java 엔터프라이즈 풀스택 플랫폼** |
| **배포** | 자체 서비스 구축 필요 | SaaS/Docker 컨테이너 | **RuoYi 관리자에 내장, 통합 배포** |
| **권한 시스템** | 없음/자체 구축 | 기본 워크스페이스 | **RBAC 3단계 역할 + 그룹 데이터 격리 + JWT 듀얼 토큰** |
| **문서 형식** | 로더 플러그인 (10-50종) | PDF/Word/Markdown (~10종) | **Tika 4.0 통합 파싱, 1000+ 형식** |
| **검색 전략** | 벡터 중심 | 벡터 + 키워드 (기본) | **LLM 쿼리 계획 → 듀얼 채널 병렬 → RRF 융합 → 클러스터 집계 → 인접 창 확장** |
| **증거 평가** | 없음/검색 점수 | 없음 | **4단계(NONE→WEAK→PARTIAL→SUFFICIENT), 미확인 적극적 거부** |
| **AI 대화** | 수동 Chain 오케스트레이션 | 사전 설정 대화 흐름 | **ReactAgent 자율 결정: 생각→도구 호출→생성** |
| **컨텍스트 관리** | 수동 잘라내기/요약 | 고정 창 | **3단계 점진적 압축** |
| **비동기 처리** | Celery/자체 구축 | 내장 큐 | **Spring Event + @Async + @Retryable (백오프 포함 3회 재시도)** |
| **가시성** | 없음/통합 필요 | 기본 로깅 | **Spring Boot Admin + 감사 로그 + LLM 사용량 통계** |
| **데이터 보안** | 없음 | 기본 암호화 | **RSA/AES 동적 API 암호화 + 마스킹 + 필드 수준 암호화** |
| **확장성** | 커스텀 플러그인 | 제한된 플러그인 마켓플레이스 | **22개 재사용 가능 공통 모듈 (OSS/SMS/이메일/워크플로우/분산 잠금/작업 스케줄링)** |

### 6대 핵심 혁신

#### 1. 🎯 LLM 기반 쿼리 계획 엔진

```
사용자 질문 → LLM 의도 분석 → 전략 자동 선택:
  ├─ DIRECT: 명확한 질문, 분해 불필요
  ├─ REWRITE: 컨텍스트 확장, 검색 키워드 최적화
  └─ DECOMPOSE: 2-3개 하위 질문으로 분할, 병렬 검색 + 집계
```

#### 2. 🔍 하이브리드 검색 + RRF + 증거 강화

```
의미 검색 (PGVector HNSW + COSINE_DISTANCE)
        +
전문 검색 (ES IK 토크나이저 + BM25)
        ↓
   RRF 융합 순위 (k=60, 극단값 억제)
        ↓
   클러스터 집계 (문서별 인접 청크 그룹화)
        ↓
   인접 창 확장 (컨텍스트를 위해 앞뒤 N개 청크 확장)
```

#### 3. 📊 4단계 증거 충분성 평가

| 단계 | 조건 | 동작 |
|------|------|------|
| **NONE** | 관련 문서 없음 | **거부**: "지식 베이스에 관련 정보가 없습니다" |
| **WEAK** | 약한 관련성만 (점수 < 임계값) | **거부** + 자료 추가 제안 |
| **PARTIAL** | 일부 하위 질문만 답변 가능 | **선택적 답변**: 증거 있는 부분만 답변, 없는 부분 표시 |
| **SUFFICIENT** | 커버리지 > 80% | **정상 생성** + 인용 추적 |

#### 4. 🧠 ReactAgent 자율 결정 아키텍처

```
[START] → 의도 분석 → 결정 노드:
  ├─ KB_SEARCH: 검색 도구 호출 (턴당 최대 1회)
  └─ CHAT: 직접 대화, 검색 없음
→ 컨텍스트 주입 (BEFORE_MODEL Hook: 요약 + 기억 + 최근 메시지)
→ LLM 생성 → SSE 스트림 출력
→ [AFTER_MODEL Hook] 기억 업데이트 → 반환
```

#### 5. 💾 3단계 점진적 단기 기억

```
L1 세션 기억 (증분 LLM 요약, 주요 사실/결정 보존)
    ↓ L1이 임계값 초과 시
L2 압축 요약 (정제된 이력, 중복 제거, 인과 관계 유지)
    ↓ L1+L2 > 50000 토큰 시
L3 런타임 잘라내기 (가장 오래된 내용 폐기, 최근 우선 + 요약 폴백)
```

#### 6. 🛡️ 엔터프라이즈 보안 및 데이터 격리

- **그룹 수준 데이터 격리**: `groupId` 필터가 벡터 검색(PGVector WHERE)과 키워드 검색(ES 필터)에 적용
- **API 암호화**: RSA/AES 동적 키, 요청마다 고유
- **필드 수준 암호화**: AES/RSA/SM2/SM4, 어노테이션 기반 무침투
- **전체 감사 추적**: AOP 작업 로깅, 생성/삭제/승인 작업 추적 가능

---

## 💻 환경 요구사항

| 구성 요소 | 버전 | 필수? | 비고 |
|------|---------|:---:|------|
| **JDK** | 21 | ✅ | Records, Virtual Threads, ZGC |
| **Maven** | 3.9+ | ✅ | 빌드 도구 |
| **PostgreSQL** | 16+ | ✅ | `pgvector` 확장 필요 |
| **Redis** | 6+ | ✅ | 캐시/분산 잠금/메시지 라우팅 |
| **Elasticsearch** | 8.x | ✅ | IK 중국어 토크나이저 |
| **Ollama** | latest | ✅ | 임베딩 모델 |
| **MinIO** | latest | ✅ | 객체 스토리지 (문서 영속성) |

---

## 🚀 빠른 시작

### 1단계: 외부 종속성 설치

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
  https://get.infini.cloud/elasticsearch/analysis-ik/8.17.4
docker restart elasticsearch

# MinIO
docker run -d --name minio -p 9000:9000 -p 9001:9001 \
  -e MINIO_ROOT_USER=minioadmin -e MINIO_ROOT_PASSWORD=minioadmin \
  minio/minio server /data --console-address ":9001"

# Ollama
curl -fsSL https://ollama.com/install.sh | sh
ollama pull qllama/bge-small-zh-v1.5
```

### 2단계: 데이터베이스 초기화

```bash
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/postgres_diting_vue.sql
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/postgres_diting_job.sql
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/rag_schema.sql
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/rag_menu.sql
```

### 3단계: 환경 변수 설정

```properties
DB_HOST=localhost;DB_PORT=5432;DB_NAME=diting_ai;DB_USERNAME=postgres;DB_PASSWORD=your_password
REDIS_HOST=localhost;REDIS_PORT=6379
AI_OPENAI_API_KEY=sk-your-deepseek-api-key
AI_OPENAI_BASE-URL=https://api.deepseek.com
AI_CHAT_MODEL=deepseek-v4-flash
AI_OLLAMA_BASE-URL=http://localhost:11434
AI_EMBEDDING_MODEL=qllama/bge-small-zh-v1.5
MINIO_ENDPOINT=http://localhost:9000
MINIO_ACCESS_KEY=minioadmin;MINIO_SECRET_KEY=minioadmin
ES_HOST=localhost;ES_PORT=9200
```

### 4단계: 백엔드 시작

```bash
cd Diting_AI_Api
mvn clean compile -DskipTests
mvn -pl diting-admin spring-boot:run
# API 문서: http://localhost:9527/doc.html
```

### 5단계: 기본 계정

| 사용자명 | 비밀번호 | 역할 |
|------|-----|------|
| `admin` | `admin123` | 최고 관리자 |

---

## 📡 API 개요

### RuoYi 관리자 API
| 접두사 | 설명 |
|---------|------|
| `/system/**` | 시스템 관리 |
| `/monitor/**` | 시스템 모니터링 |
| `/tool/**` | 시스템 도구 |
| `/auth/**` | 인증 |

### Diting RAG AI API
| 그룹 | 접두사 | 설명 |
|------|---------|------|
| **그룹** | `/rag/groups` | 그룹 관리 |
| **문서** | `/rag/documents` | 문서 업로드/미리보기/다운로드 |
| **Q&A** | `/rag/qa` | 지식 베이스 Q&A |
| **어시스턴트** | `/rag/assistant` | AI 채팅 + SSE 스트리밍 |

---

## 🤝 기여

Pull Request를 환영합니다.

- 코드 컴파일: `mvn clean compile -DskipTests`
- 기존 코드 스타일 및 명명 규칙 준수
- 새로운 기능에 JavaDoc/주석 포함

## 📄 라이선스

[MIT](LICENSE) 라이선스에 따라 제공됩니다.

---

<p align="center">
  <sub>Made with ❤️ by the Diting team</sub>
</p>
