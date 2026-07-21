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
  <strong>RuoYi-Vue-Plus 6.0 ベースの RAG + AI Agent エンタープライズインテリジェントナレッジプラットフォーム</strong>
</p>

<p align="center">
  エンタープライズバックエンド管理フレームワークと RAG 検索拡張生成技術の融合 · すべての回答に根拠を
</p>

<p align="center">
  <a href="#-プラットフォーム概要">概要</a> ·
  <a href="#-システムアーキテクチャ">アーキテクチャ</a> ·
  <a href="#-主要ハイライト">ハイライト</a> ·
  <a href="#-rag比較">RAG比較</a> ·
  <a href="#-環境要件">要件</a> ·
  <a href="#-クイックスタート">クイックスタート</a> ·
  <a href="#-設定詳細">設定</a> ·
  <a href="#-プロジェクト構造">構造</a>
</p>

---

## 📖 プラットフォーム概要

**Diting AI** は、**RuoYi-Vue-Plus 6.0** と **自社開発 Diting RAG 知識エンジン** を深く統合したプロダクトです：

| 機能ソース | 提供機能 |
|----------|-----------|
| **RuoYi-Vue-Plus 6.0** | エンタープライズバックエンド管理：RBAC権限（ユーザー/ロール/メニュー/部署）、マルチデバイス認証（JWT + クライアント管理）、データ権限/マスキング/暗号化、コードジェネレーター、OSSファイル管理、分散ロック/冪等性、分散ジョブスケジューリング（SnailJob）、SSE/WebSocket統合メッセージング、ワークフロー（Warm-Flow）、Sa-Token権限フレームワーク、Spring Boot Admin監視 |
| **自社開発 Diting RAG** | AI知識ベース：マルチフォーマット文書解析（Tika 1000+形式）、チャンクアップロード/再開可能アップロード、ETL非同期パイプライン（解析→チャンク化→ベクトル化→インデックス）、ハイブリッド検索（PGVectorセマンティック + ESキーワード + RRF融合）、LLMクエリ計画 + 4段階証拠評価、ReactAgentアシスタント、3段階短期記憶圧縮、SSEストリーミングチャット、引用追跡 |

### 技術スタック

| レイヤー | 技術 | バージョン |
|------|------|------|
| **言語** | Java | **21** |
| **フレームワーク** | Spring Boot | **4.1.0** |
| **ORM** | MyBatis-Plus | 3.5.16 |
| **認証** | Sa-Token (JWT) | 1.45.0 |
| **データベース** | PostgreSQL + pgvector | 16+ |
| **キャッシュ** | Redis + Redisson | 7+ / 4.6.1 |
| **検索エンジン** | Elasticsearch | 8.x |
| **ストレージ** | MinIO | S3互換 |
| **AI チャット** | Spring AI OpenAI（DeepSeek） | 2.0.0 |
| **AI 埋め込み** | Spring AI Ollama（bge-small-zh） | 2.0.0 |
| **ベクトルストア** | PGVector (HNSW + COSINE) | 512次元 |
| **文書解析** | Apache Tika 4.0 | 1000+形式 |
| **Webサーバー** | Jetty（Nettyベース） | — |
| **ビルドツール** | Maven | 3.9+ |

---

## 🏗️ システムアーキテクチャ

```mermaid
graph TB
    subgraph フロントエンド
        A[Vue 3 SPA<br/>Element Plus + Pinia]
    end

    subgraph ゲートウェイ
        B[Sa-Token JWT認証<br/>RSA/AES API暗号化<br/>XSS/重複リクエスト防止]
    end

    subgraph RuoYi管理
        C1[システム管理<br/>ユーザー/ロール/メニュー/部署]
        C2[システム監視<br/>オンラインユーザー/監査ログ/サービス監視]
        C3[システムツール<br/>コード生成/フォーム構築]
    end

    subgraph 自社開発 Diting RAGエンジン
        D1[グループコラボ<br/>招待/承認/メンバー管理]
        D2[文書管理<br/>チャンクアップロード/ETLパイプライン]
        D3[知識Q&A<br/>クエリ計画/ハイブリッド検索/証拠評価]
        D4[AIアシスタント<br/>ReactAgent/SSEストリーミング/短期記憶]
    end

    subgraph データと検索エンジン
        E1[(PostgreSQL + pgvector<br/>HNSWベクトルインデックス)]
        E2[(Redis<br/>キャッシュ/分散ロック<br/>SSEメッセージルーティング)]
        E3[(Elasticsearch<br/>IKトークナイザ<br/>BM25キーワード検索)]
        E4[(MinIO<br/>オブジェクトストレージ<br/>文書永続化)]
    end

    subgraph AIモデル層
        F1[DeepSeek<br/>チャットモデル]
        F2[Ollama<br/>bge-small-zh-v1.5<br/>埋め込みモデル]
    end

    A --> B
    B --> C1 & C2 & C3 & D1 & D2 & D3 & D4
    D2 --> E4
    D2 -.->|Spring Event非同期トリガー| D2
    D3 --> E1 & E3 & F1
    D4 --> D3 & F1
    D2 --> E1 & E3
    D2 --> F2
```

---

## 🔥 主要ハイライト

### RuoYi-Vue-Plus エンタープライズ機能

<table>
<tr><td width="50%">

**🔐 セキュリティと認証**
- **JWTデュアルトークン**: アクセストークン + リフレッシュトークン（httpOnly Cookie + DBローテーション）
- **RSA/AES ハイブリッド暗号化**: リクエスト毎の動的キー、MITM対策
- **Sa-Token権限**: 複雑な式(AND/OR)、2FA、HttpBasic
- **データ権限**: MyBatis-Plusプラグイン透過的インターセプション
- **データマスキング + 暗号化**: アノテーション駆動、AES/RSA/SM2/SM4対応
- **XSS保護** + **重複リクエストフィルタリング** + **IPブラックリスト**

</td><td width="50%">

**🛠️ すぐに使える管理機能**
- **システム管理**: ユーザー/ロール/メニュー/部署/役職/辞書/パラメータ/通知
- **システム監視**: オンラインユーザー/監査ログ/ログインログ/サービス/キャッシュ監視
- **システムツール**: マルチDSコード生成/OSSファイル管理/フォーム構築
- **サードパーティ統合**: JustAuth (WeChat/QQ/DingTalk/GitHub, 15+プラットフォーム)
- **メッセージング**: SSE/WebSocketデュアルモード、分散セッション同期
- **ワークフロー**: Warm-Flow承認エンジン（転送/委任/並行承認/共同承認）

</td></tr>
</table>

### 自社開発 Diting RAG AI機能

<table>
<tr><td width="50%">

**🤖 AIエージェント会話エンジン**
- **ReactAgent** グラフエンジン: 「思考→ツール呼び出し→応答生成」
- **デュアルモード切替**: CHAT / KB_SEARCH、同一セッション内動的切替
- **ツールオーケストレーション**: エージェントが自律的に検索ツール呼び出しを決定
- **SSEストリーミング出力**: トークン単位のプッシュ、デルタ重複除去 + 完了フォールバック
- **3段階短期記憶**: セッション記憶 → 圧縮要約 → ランタイム切り詰め

</td><td width="50%">

**🔍 フルRAGパイプライン**
- **文書解析**: Tika 4.0, 1000+形式（PDF/Word/Excel/PPT/HTML/RTF/EPUB...）
- **ETL非同期パイプライン**: Spring Event + @Async + @Retryable, 7ステップ自動化
- **ハイブリッド検索**: PGVector（セマンティック）+ ES（キーワード）, RRF融合
- **クエリ計画**: LLMがDIRECT/REWRITE/DECOMPOSE戦略を自動選択
- **4段階証拠評価**: NONE→WEAK→PARTIAL→SUFFICIENT, 不明時は拒否
- **引用追跡**: すべての回答にソースチャンク、文書名、関連性スコアを含む

</td></tr>
</table>

---

## 🆚 RAG比較と優位性

| 次元 | LangChain/LlamaIndex | Dify/FastGPT | 自社開発 Diting RAG |
|------|----------------------|----------------|-----------------|
| **ポジショニング** | Python開発フレームワーク | ローコードプラットフォーム | **Javaエンタープライズフルスタック** |
| **デプロイ** | 自前サービス構築必要 | SaaS/Dockerコンテナ | **RuoYi管理に組み込み、統合デプロイ** |
| **権限システム** | なし/自前構築 | 基本ワークスペース | **RBAC 3段階ロール + グループデータ分離 + JWTデュアルトークン** |
| **文書形式** | ローダープラグイン(10-50種) | PDF/Word/Markdown(~10種) | **Tika 4.0統合解析, 1000+形式** |
| **検索戦略** | ベクトル中心 | ベクトル+キーワード(基本) | **LLMクエリ計画→デュアルチャネル並列→RRF融合→クラスター集約→隣接窓拡張** |
| **証拠評価** | なし/検索スコア | なし | **4段階(NONE→WEAK→PARTIAL→SUFFICIENT), 不明時は積極的拒否** |
| **AI会話** | 手動Chain編成 | プリセット会話フロー | **ReactAgent自律決定: 思考→ツール呼出→生成** |
| **コンテキスト管理** | 手動切り詰め/要約 | 固定窓 | **3段階段階的圧縮** |
| **非同期処理** | Celery/自前構築 | 内蔵キュー | **Spring Event + @Async + @Retryable(バックオフ付き3回再試行)** |
| **可観測性** | なし/統合必要 | 基本ログ | **Spring Boot Admin + 監査ログ + LLM使用量統計** |
| **データセキュリティ** | なし | 基本暗号化 | **RSA/AES動的API暗号化 + マスキング + フィールドレベル暗号化** |
| **拡張性** | カスタムプラグイン | 限定プラグインマーケット | **22再利用可能共通モジュール(OSS/SMS/メール/ワークフロー/分散ロック/ジョブ)** |

### 6大コア革新

#### 1. 🎯 LLM駆動クエリ計画エンジン

```
ユーザー質問 → LLM意図分析 → 戦略自動選択:
  ├─ DIRECT: 明確な質問、分解不要
  ├─ REWRITE: コンテキスト拡張、検索キーワード最適化
  └─ DECOMPOSE: 2-3のサブ質問に分割、並列検索+集約
```

#### 2. 🔍 ハイブリッド検索 + RRF + 証拠強化

```
セマンティック検索（PGVector HNSW + COSINE_DISTANCE）
        +
全文検索（ES IKトークナイザ + BM25）
        ↓
   RRF融合ランキング（k=60, 極端値抑制）
        ↓
   クラスター集約（文書別隣接チャンクグループ化）
        ↓
   隣接窓拡張（コンテキスト用に前後Nチャンク拡張）
```

#### 3. 📊 4段階証拠十分性評価

| レベル | 条件 | 動作 |
|------|------|------|
| **NONE** | 関連文書なし | **拒否**: 「知識ベースに関連情報がありません」 |
| **WEAK** | 弱い関連性のみ（スコア < 閾値） | **拒否** + 資料追加提案 |
| **PARTIAL** | 一部のサブ質問のみ回答可能 | **選択的回答**: 証拠ある部分のみ回答、ない部分をマーク |
| **SUFFICIENT** | カバレッジ > 80% | **通常生成** + 引用追跡 |

#### 4. 🧠 ReactAgent自律決定アーキテクチャ

```
[START] → 意図分析 → 決定ノード:
  ├─ KB_SEARCH: 検索ツール呼出（ターン毎最大1回）
  └─ CHAT: 直接会話、検索なし
→ コンテキスト注入（BEFORE_MODEL Hook: 要約 + 記憶 + 最近のメッセージ）
→ LLM生成 → SSEストリーム出力
→ [AFTER_MODEL Hook] 記憶更新 → 返却
```

#### 5. 💾 3段階段階的短期記憶

```
L1 セッション記憶（増分LLM要約、主要事実/決定を保持）
    ↓ L1が閾値超過時
L2 圧縮要約（精錬された履歴、冗長性除去、因果連鎖保持）
    ↓ L1+L2 > 50000トークン時
L3 ランタイム切り詰め（最古コンテンツ破棄、最近優先 + 要約フォールバック）
```

#### 6. 🛡️ エンタープライズセキュリティとデータ分離

- **グループレベルデータ分離**: `groupId`フィルタがベクトル検索とキーワード検索に適用
- **API暗号化**: RSA/AES動的キー、リクエスト毎に一意
- **フィールドレベル暗号化**: AES/RSA/SM2/SM4、アノテーション駆動ゼロ侵入
- **完全監査証跡**: AOP操作ログ、作成/削除/承認アクション追跡可能

---

## 💻 環境要件

| コンポーネント | バージョン | 必須? | 備考 |
|------|---------|:---:|------|
| **JDK** | 21 | ✅ | Records, Virtual Threads, ZGC |
| **Maven** | 3.9+ | ✅ | ビルドツール |
| **PostgreSQL** | 16+ | ✅ | `pgvector`拡張必要 |
| **Redis** | 6+ | ✅ | キャッシュ/分散ロック/メッセージルーティング |
| **Elasticsearch** | 8.x | ✅ | IK中国語トークナイザ |
| **Ollama** | latest | ✅ | 埋め込みモデル |
| **MinIO** | latest | ✅ | オブジェクトストレージ |

---

## 🚀 クイックスタート

### ステップ1: 外部依存のインストール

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

### ステップ2: データベース初期化

```bash
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/postgres_diting_vue.sql
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/postgres_diting_job.sql
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/rag_schema.sql
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/rag_menu.sql
```

### ステップ3: 環境変数設定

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

### ステップ4: バックエンド起動

```bash
cd Diting_AI_Api
mvn clean compile -DskipTests
mvn -pl diting-admin spring-boot:run
# API ドキュメント: http://localhost:9527/doc.html
```

### ステップ5: デフォルトアカウント

| ユーザー名 | パスワード | ロール |
|------|-----|------|
| `admin` | `admin123` | スーパー管理者 |

---

## 📡 API概要

| プレフィックス | 説明 |
|---------|------|
| `/system/**` | システム管理 |
| `/monitor/**` | システム監視 |
| `/tool/**` | システムツール |
| `/auth/**` | 認証 |
| `/rag/groups` | グループ管理 |
| `/rag/documents` | 文書管理 |
| `/rag/qa` | 知識Q&A |
| `/rag/assistant` | AIアシスタント |

---

## 🤝 貢献

PR歓迎。提出前に `mvn clean compile -DskipTests` が通ることを確認してください。

## 📄 ライセンス

[MIT](LICENSE)

---

<p align="center">
  <sub>Made with ❤️ by the Diting team</sub>
</p>
