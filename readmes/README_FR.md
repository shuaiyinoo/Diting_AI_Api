<div align="center">

[![Java 21](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot 4.1](https://img.shields.io/badge/Spring_Boot-4.1.0-6DB33F?style=flat-square&logo=springboot&logoColor=white)](https://spring.io/)
[![Sa-Token](https://img.shields.io/badge/SaToken-1.45.0-00B4D2?style=flat-square)](https://sa-token.cc/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16+-4169E1?style=flat-square&logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Apache Tika 4](https://img.shields.io/badge/Tika-4.0-8B4513?style=flat-square)](https://tika.apache.org/)
[![License MIT](https://img.shields.io/badge/Licence-MIT-yellow?style=flat-square)](LICENSE)

</div>

<br>

<h1 align="center">Diting AI</h1>

<p align="center">
  <strong>Plateforme de connaissances intelligentes RAG + AI Agent basée sur RuoYi-Vue-Plus 6.0</strong>
</p>

<p align="center">
  Intégration de la gestion backend d'entreprise avec la génération augmentée par récupération RAG · Chaque réponse est fondée sur des preuves
</p>

<p align="center">
  <a href="#-présentation">Présentation</a> ·
  <a href="#-architecture">Architecture</a> ·
  <a href="#-points-forts">Points forts</a> ·
  <a href="#-comparaison-rag">Comparaison RAG</a> ·
  <a href="#-prérequis">Prérequis</a> ·
  <a href="#-démarrage-rapide">Démarrage</a> ·
  <a href="#-configuration">Configuration</a> ·
  <a href="#-structure-du-projet">Structure</a>
</p>

---

## 📖 Présentation

**Diting AI** est l'intégration profonde de **RuoYi-Vue-Plus 6.0** avec le **moteur de connaissances Diting RAG auto-développé** :

| Source | Capacités |
|----------|-----------|
| **RuoYi-Vue-Plus 6.0** | Backend entreprise : RBAC (Utilisateurs/Rôles/Menus/Départements), Authentification multi-appareil (JWT + Gestion clients), Permissions/Masquage/Chiffrement des données, Générateur de code, Gestion de fichiers OSS, Verrou distribué/Idempotence, Planification de tâches distribuées (SnailJob), Messagerie unifiée SSE/WebSocket, Workflow (Warm-Flow), Framework de permissions Sa-Token, Supervision Spring Boot Admin |
| **Diting RAG auto-développé** | Base de connaissances IA : Analyse multi-format (Tika 1000+ formats), Téléchargement fragmenté/Reprise, Pipeline ETL asynchrone (Analyse→Segmentation→Vectorisation→Indexation), Recherche hybride (Sémantique PGVector + Mots-clés ES + Fusion RRF), Planification de requête LLM + Évaluation des preuves à 4 niveaux, Assistant ReactAgent, Compression mémoire 3 niveaux, Chat streaming SSE, Traçabilité des citations |

### Stack technologique

| Couche | Technologie | Version |
|------|------|------|
| **Langage** | Java | **21** |
| **Framework** | Spring Boot | **4.1.0** |
| **ORM** | MyBatis-Plus | 3.5.16 |
| **Auth** | Sa-Token (JWT) | 1.45.0 |
| **Base de données** | PostgreSQL + pgvector | 16+ |
| **Cache** | Redis + Redisson | 7+ / 4.6.1 |
| **Recherche** | Elasticsearch | 8.x |
| **Stockage** | MinIO | Compatible S3 |
| **Chat IA** | Spring AI OpenAI (DeepSeek) | 2.0.0 |
| **Embedding IA** | Spring AI Ollama (bge-small-zh) | 2.0.0 |
| **Stockage vectoriel** | PGVector (HNSW + COSINE) | 512-dim |
| **Analyse documents** | Apache Tika 4.0 | 1000+ formats |
| **Serveur Web** | Jetty (basé Netty) | — |
| **Outil de build** | Maven | 3.9+ |

---

## 🏗️ Architecture du système

```mermaid
graph TB
    subgraph Frontend
        A[Vue 3 SPA<br/>Element Plus + Pinia]
    end

    subgraph Passerelle
        B[Auth Sa-Token JWT<br/>Chiffrement API RSA/AES<br/>Protection XSS/Demandes en double]
    end

    subgraph Administration RuoYi
        C1[Gestion système<br/>Utilisateur/Rôle/Menu/Département]
        C2[Supervision système<br/>Utilisateurs en ligne/Logs d'audit/Supervision services]
        C3[Outils système<br/>Générateur de code/Constructeur de formulaires]
    end

    subgraph Moteur Diting RAG auto-développé
        D1[Collaboration de groupe<br/>Invitation/Approbation/Gestion membres]
        D2[Gestion documents<br/>Upload fragmenté/Pipeline ETL]
        D3[Q&A Connaissances<br/>Planification requête/Recherche hybride/Évaluation preuves]
        D4[Assistant IA<br/>ReactAgent/Streaming SSE/Mémoire court terme]
    end

    subgraph Moteurs de données et recherche
        E1[(PostgreSQL + pgvector<br/>Index vectoriel HNSW)]
        E2[(Redis<br/>Cache/Verrou distribué<br/>Routage messages SSE)]
        E3[(Elasticsearch<br/>Tokeniseur IK<br/>Recherche mots-clés BM25)]
        E4[(MinIO<br/>Stockage objets<br/>Persistance documents)]
    end

    subgraph Couche modèles IA
        F1[DeepSeek<br/>Modèle Chat]
        F2[Ollama<br/>bge-small-zh-v1.5<br/>Modèle Embedding]
    end

    A --> B
    B --> C1 & C2 & C3 & D1 & D2 & D3 & D4
    D2 --> E4
    D2 -.->|Déclencheur asynchrone Spring Event| D2
    D3 --> E1 & E3 & F1
    D4 --> D3 & F1
    D2 --> E1 & E3
    D2 --> F2
```

---

## 🔥 Points forts

### Capacités entreprise RuoYi-Vue-Plus

<table>
<tr><td width="50%">

**🔐 Sécurité et authentification**
- **JWT Double jeton** : Access Token + Refresh Token (Cookie httpOnly + Rotation BD)
- **Chiffrement hybride RSA/AES** : Clé dynamique par requête, protection MITM
- **Permissions Sa-Token** : Expressions complexes (AND/OR), 2FA, HttpBasic
- **Permissions de données** : Plugin MyBatis-Plus, interception transparente
- **Masquage + Chiffrement** : Piloté par annotations, support AES/RSA/SM2/SM4
- **Protection XSS** + **Filtrage anti-doublon** + **Liste noire IP**

</td><td width="50%">

**🛠️ Fonctionnalités d'administration prêtes à l'emploi**
- **Gestion système** : Utilisateurs/Rôles/Menus/Départements/Postes/Dictionnaires/Paramètres/Avis
- **Supervision système** : Utilisateurs en ligne/Logs d'audit/Logs de connexion/Supervision services
- **Outils système** : Générateur de code multi-BD/Gestion fichiers OSS/Constructeur formulaires
- **Intégration tierce** : JustAuth (WeChat/QQ/DingTalk/GitHub, 15+ plateformes)
- **Messagerie** : Mode double SSE/WebSocket, synchronisation de session distribuée
- **Workflow** : Moteur d'approbation Warm-Flow

</td></tr>
</table>

### Capacités IA Diting RAG auto-développé

<table>
<tr><td width="50%">

**🤖 Moteur de conversation Agent IA**
- **ReactAgent** : « Réfléchir→Appeler outil→Générer réponse »
- **Double mode** : CHAT / KB_SEARCH, commutation dynamique dans la même session
- **Orchestration d'outils** : L'Agent décide de manière autonome d'appeler l'outil de recherche
- **Sortie streaming SSE** : Push token par token, déduplication delta + fallback
- **Mémoire court terme 3 niveaux** : Mémoire session → Résumé compact → Troncature runtime

</td><td width="50%">

**🔍 Pipeline RAG complet**
- **Analyse documents** : Tika 4.0, 1000+ formats (PDF/Word/Excel/PPT/HTML/RTF/EPUB...)
- **Pipeline ETL asynchrone** : Spring Event + @Async + @Retryable, automatisation 7 étapes
- **Recherche hybride** : PGVector (sémantique) + ES (mots-clés), fusion RRF
- **Planification de requête** : LLM sélectionne automatiquement DIRECT/REWRITE/DECOMPOSE
- **Évaluation preuves 4 niveaux** : NONE→WEAK→PARTIAL→SUFFICIENT, rejette l'inconnu
- **Traçabilité des citations** : Chaque réponse inclut chunks source, noms de documents, scores

</td></tr>
</table>

---

## 🆚 Comparaison RAG et avantages

| Dimension | LangChain/LlamaIndex | Dify/FastGPT | Diting RAG auto-développé |
|------|----------------------|----------------|-----------------|
| **Positionnement** | Framework Python | Plateforme low-code | **Full-stack Java entreprise** |
| **Déploiement** | Services auto-construits | SaaS/Docker | **Intégré dans l'admin RuoYi** |
| **Permissions** | Aucune/auto-construites | Workspace basique | **RBAC 3 niveaux + Isolation groupe + JWT double jeton** |
| **Formats documents** | Plugins loader (10-50) | PDF/Word/MD (~10) | **Tika 4.0, 1000+ formats** |
| **Stratégie recherche** | Centrée vecteur | Vecteur+Mot-clé (basique) | **Planification LLM → Double canal → RRF → Cluster → Fenêtre** |
| **Évaluation preuves** | Aucune/Scores | Aucune | **4 niveaux (NONE→WEAK→PARTIAL→SUFFICIENT)** |
| **Conversation IA** | Chaîne manuelle | Flux prédéfinis | **ReactAgent autonome** |
| **Gestion contexte** | Troncature manuelle | Fenêtre fixe | **Compression progressive 3 niveaux** |
| **Traitement asynchrone** | Celery/auto-construit | File intégrée | **Spring Event + @Async + @Retryable** |
| **Observabilité** | Aucune/intégration nécessaire | Logging basique | **Spring Boot Admin + Audit + Statistiques LLM** |
| **Sécurité données** | Aucune | Chiffrement basique | **RSA/AES dynamique + Masquage + Chiffrement niveau champ** |
| **Extensibilité** | Plugins personnalisés | Marketplace limité | **22 modules réutilisables** |

### Six innovations fondamentales

#### 1. 🎯 Planification de requête pilotée par LLM

```
Question utilisateur → Analyse d'intention LLM → Sélection automatique de stratégie :
  ├─ DIRECT : Question claire, pas de décomposition nécessaire
  ├─ REWRITE : Étendre le contexte, optimiser les mots-clés de recherche
  └─ DECOMPOSE : Diviser en 2-3 sous-questions, recherche parallèle + agrégation
```

#### 2. 🔍 Recherche hybride + RRF + Renforcement des preuves

```
Recherche sémantique (PGVector HNSW + COSINE_DISTANCE) + Recherche texte intégral (ES IK + BM25)
    → Fusion RRF (k=60) → Agrégation par cluster → Extension de fenêtre voisine
```

#### 3. 📊 Évaluation de suffisance des preuves à quatre niveaux

| Niveau | Condition | Comportement |
|------|------|------|
| **NONE** | Aucun document pertinent | **Rejet** |
| **WEAK** | Documents faiblement pertinents | **Rejet** + suggestion d'ajout |
| **PARTIAL** | Partiellement répondable | **Réponse sélective** |
| **SUFFICIENT** | Couverture > 80% | **Génération normale** + citations |

#### 4. 🧠 Architecture de décision autonome ReactAgent
#### 5. 💾 Mémoire court terme progressive à trois niveaux
#### 6. 🛡️ Sécurité entreprise et isolation des données

---

## 💻 Prérequis

| Composant | Version | Requis? | Notes |
|------|---------|:---:|------|
| **JDK** | 21 | ✅ | Records, Threads virtuels, ZGC |
| **Maven** | 3.9+ | ✅ | Outil de build |
| **PostgreSQL** | 16+ | ✅ | Extension `pgvector` requise |
| **Redis** | 6+ | ✅ | Cache/Verrou distribué/Routage messages |
| **Elasticsearch** | 8.x | ✅ | Tokeniseur chinois IK |
| **Ollama** | latest | ✅ | Modèle Embedding |
| **MinIO** | latest | ✅ | Stockage objets |

---

## 🚀 Démarrage rapide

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

# Initialiser la base de données
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/postgres_diting_vue.sql
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/postgres_diting_job.sql
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/rag_schema.sql
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/rag_menu.sql

# Démarrer
cd Diting_AI_Api
mvn clean compile -DskipTests
mvn -pl diting-admin spring-boot:run
# Documentation API : http://localhost:9527/doc.html
```

**Compte par défaut :** `admin` / `admin123` (Super Administrateur)

## 🤝 Contribuer · 📄 Licence

PRs bienvenus. Sous licence [MIT](LICENSE).

<p align="center"><sub>Made with ❤️ by the Diting team</sub></p>
