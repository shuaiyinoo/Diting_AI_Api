<div align="center">

[![Java 21](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot 4.1](https://img.shields.io/badge/Spring_Boot-4.1.0-6DB33F?style=flat-square&logo=springboot&logoColor=white)](https://spring.io/)
[![Sa-Token](https://img.shields.io/badge/SaToken-1.45.0-00B4D2?style=flat-square)](https://sa-token.cc/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16+-4169E1?style=flat-square&logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Apache Tika 4](https://img.shields.io/badge/Tika-4.0-8B4513?style=flat-square)](https://tika.apache.org/)
[![License MIT](https://img.shields.io/badge/Licencia-MIT-yellow?style=flat-square)](LICENSE)

</div>

<br>

<h1 align="center">Diting AI</h1>

<p align="center">
  <strong>Plataforma de Conocimiento Inteligente RAG + AI Agent basada en RuoYi-Vue-Plus 6.0</strong>
</p>

<p align="center">
  Integrando gestión backend empresarial con generación aumentada por recuperación RAG · Cada respuesta está basada en evidencia
</p>

<p align="center">
  <a href="#-presentación">Presentación</a> ·
  <a href="#-arquitectura">Arquitectura</a> ·
  <a href="#-destacados">Destacados</a> ·
  <a href="#-comparación-rag">Comparación RAG</a> ·
  <a href="#-requisitos">Requisitos</a> ·
  <a href="#-inicio-rápido">Inicio Rápido</a> ·
  <a href="#-configuración">Configuración</a> ·
  <a href="#-estructura">Estructura</a>
</p>

---

## 📖 Presentación

**Diting AI** es la integración profunda de **RuoYi-Vue-Plus 6.0** con el **motor de conocimiento Diting RAG autodesarrollado**:

| Fuente | Capacidades |
|----------|-----------|
| **RuoYi-Vue-Plus 6.0** | Backend empresarial: RBAC (Usuarios/Roles/Menús/Departamentos), Autenticación multi-dispositivo (JWT + Gestión de clientes), Permisos/Enmascaramiento/Cifrado de datos, Generador de código, Gestión de archivos OSS, Bloqueo distribuido/Idempotencia, Planificación de trabajos distribuidos (SnailJob), Mensajería unificada SSE/WebSocket, Flujo de trabajo (Warm-Flow), Framework de permisos Sa-Token, Monitoreo Spring Boot Admin |
| **Diting RAG autodesarrollado** | Base de conocimiento IA: Análisis multi-formato (Tika 1000+ formatos), Carga fragmentada/Reanudable, Pipeline ETL asíncrono (Análisis→Fragmentación→Vectorización→Indexación), Búsqueda híbrida (Semántica PGVector + Palabras clave ES + Fusión RRF), Planificación de consulta LLM + Evaluación de evidencia 4 niveles, Asistente ReactAgent, Compresión de memoria 3 niveles, Chat streaming SSE, Trazabilidad de citas |

### Stack Tecnológico

| Capa | Tecnología | Versión |
|------|------|------|
| **Lenguaje** | Java | **21** |
| **Framework** | Spring Boot | **4.1.0** |
| **ORM** | MyBatis-Plus | 3.5.16 |
| **Auth** | Sa-Token (JWT) | 1.45.0 |
| **Base de datos** | PostgreSQL + pgvector | 16+ |
| **Caché** | Redis + Redisson | 7+ / 4.6.1 |
| **Búsqueda** | Elasticsearch | 8.x |
| **Almacenamiento** | MinIO | Compatible S3 |
| **Chat IA** | Spring AI OpenAI (DeepSeek) | 2.0.0 |
| **Embedding IA** | Spring AI Ollama (bge-small-zh) | 2.0.0 |
| **Almacén vectorial** | PGVector (HNSW + COSINE) | 512-dim |
| **Análisis docs** | Apache Tika 4.0 | 1000+ formatos |
| **Servidor Web** | Jetty (basado en Netty) | — |
| **Herramienta build** | Maven | 3.9+ |

---

## 🏗️ Arquitectura del Sistema

```mermaid
graph TB
    subgraph Frontend
        A[Vue 3 SPA<br/>Element Plus + Pinia]
    end

    subgraph Gateway
        B[Auth Sa-Token JWT<br/>Cifrado API RSA/AES<br/>Protección XSS/Solicitudes duplicadas]
    end

    subgraph Admin RuoYi
        C1[Gestión sistema<br/>Usuario/Rol/Menú/Departamento]
        C2[Monitoreo sistema<br/>Usuarios online/Logs auditoría/Monitor servicios]
        C3[Herramientas sistema<br/>Generador código/Constructor formularios]
    end

    subgraph Motor Diting RAG autodesarrollado
        D1[Colaboración grupal<br/>Invitar/Aprobar/Gestión miembros]
        D2[Gestión documentos<br/>Carga fragmentada/Pipeline ETL]
        D3[Q&A Conocimiento<br/>Planificación consulta/Búsqueda híbrida/Evaluación evidencia]
        D4[Asistente IA<br/>ReactAgent/Streaming SSE/Memoria corto plazo]
    end

    subgraph Motores de datos y búsqueda
        E1[(PostgreSQL + pgvector<br/>Índice vectorial HNSW)]
        E2[(Redis<br/>Caché/Bloqueo distribuido<br/>Enrutamiento mensajes SSE)]
        E3[(Elasticsearch<br/>Tokenizador IK<br/>Búsqueda palabras clave BM25)]
        E4[(MinIO<br/>Almacenamiento objetos<br/>Persistencia documentos)]
    end

    subgraph Capa modelos IA
        F1[DeepSeek<br/>Modelo Chat]
        F2[Ollama<br/>bge-small-zh-v1.5<br/>Modelo Embedding]
    end

    A --> B
    B --> C1 & C2 & C3 & D1 & D2 & D3 & D4
    D2 --> E4
    D2 -.->|Disparador asíncrono Spring Event| D2
    D3 --> E1 & E3 & F1
    D4 --> D3 & F1
    D2 --> E1 & E3
    D2 --> F2
```

---

## 🔥 Destacados

### Capacidades empresariales RuoYi-Vue-Plus

<table>
<tr><td width="50%">

**🔐 Seguridad y Autenticación**
- **JWT Doble Token**: Access Token + Refresh Token (Cookie httpOnly + Rotación BD)
- **Cifrado híbrido RSA/AES**: Clave dinámica por solicitud, protección MITM
- **Permisos Sa-Token**: Expresiones complejas (AND/OR), 2FA, HttpBasic
- **Permisos de datos**: Plugin MyBatis-Plus, intercepción transparente
- **Enmascaramiento + Cifrado**: Basado en anotaciones, soporte AES/RSA/SM2/SM4
- **Protección XSS** + **Filtrado anti-duplicado** + **Lista negra IP**

</td><td width="50%">

**🛠️ Funciones de administración listas para usar**
- **Gestión del sistema**: Usuarios/Roles/Menús/Departamentos/Puestos/Diccionarios/Parámetros/Avisos
- **Monitoreo del sistema**: Usuarios online/Logs auditoría/Logs login/Monitor servicios
- **Herramientas del sistema**: Generador código multi-BD/Gestión archivos OSS/Constructor formularios
- **Integración terceros**: JustAuth (WeChat/QQ/DingTalk/GitHub, 15+ plataformas)
- **Mensajería**: Modo dual SSE/WebSocket, sincronización sesión distribuida
- **Flujo de trabajo**: Motor aprobación Warm-Flow

</td></tr>
</table>

### Capacidades IA Diting RAG autodesarrollado

<table>
<tr><td width="50%">

**🤖 Motor de conversación Agente IA**
- **ReactAgent**: "Pensar→Llamar herramienta→Generar respuesta"
- **Modo dual**: CHAT / KB_SEARCH, conmutación dinámica en misma sesión
- **Orquestación herramientas**: El Agente decide autónomamente si llama a la herramienta de búsqueda
- **Salida streaming SSE**: Push token por token, deduplicación delta + fallback
- **Memoria corto plazo 3 niveles**: Memoria sesión → Resumen compacto → Truncado runtime

</td><td width="50%">

**🔍 Pipeline RAG completo**
- **Análisis documentos**: Tika 4.0, 1000+ formatos (PDF/Word/Excel/PPT/HTML/RTF/EPUB...)
- **Pipeline ETL asíncrono**: Spring Event + @Async + @Retryable, automatización 7 pasos
- **Búsqueda híbrida**: PGVector (semántica) + ES (palabras clave), fusión RRF
- **Planificación consulta**: LLM selecciona automáticamente DIRECT/REWRITE/DECOMPOSE
- **Evaluación evidencia 4 niveles**: NONE→WEAK→PARTIAL→SUFFICIENT, rechaza lo desconocido
- **Trazabilidad citas**: Cada respuesta incluye chunks fuente, nombres documentos, puntuaciones

</td></tr>
</table>

---

## 🆚 Comparación RAG y ventajas

| Dimensión | LangChain/LlamaIndex | Dify/FastGPT | Diting RAG autodesarrollado |
|------|----------------------|----------------|-----------------|
| **Posicionamiento** | Framework Python | Plataforma low-code | **Full-stack Java empresarial** |
| **Despliegue** | Servicios auto-construidos | SaaS/Docker | **Integrado en admin RuoYi** |
| **Permisos** | Ninguno/auto-construido | Workspace básico | **RBAC 3 niveles + Aislamiento grupo + JWT doble token** |
| **Formatos docs** | Plugins loader (10-50) | PDF/Word/MD (~10) | **Tika 4.0, 1000+ formatos** |
| **Estrategia búsqueda** | Centrada en vector | Vector+Palabra clave (básico) | **Planificación LLM → Doble canal → RRF → Cluster → Ventana** |
| **Evaluación evidencia** | Ninguna/Puntuaciones | Ninguna | **4 niveles (NONE→WEAK→PARTIAL→SUFFICIENT)** |
| **Conversación IA** | Cadena manual | Flujos predefinidos | **ReactAgent autónomo** |
| **Gestión contexto** | Truncado manual | Ventana fija | **Compresión progresiva 3 niveles** |
| **Procesamiento asíncrono** | Celery/auto-construido | Cola integrada | **Spring Event + @Async + @Retryable** |
| **Observabilidad** | Ninguna/necesita integración | Logging básico | **Spring Boot Admin + Auditoría + Estadísticas LLM** |
| **Seguridad datos** | Ninguna | Cifrado básico | **RSA/AES dinámico + Enmascaramiento + Cifrado nivel campo** |
| **Extensibilidad** | Plugins personalizados | Marketplace limitado | **22 módulos reutilizables** |

---

## 💻 Requisitos

| Componente | Versión | ¿Requerido? | Notas |
|------|---------|:---:|------|
| **JDK** | 21 | ✅ | Records, Virtual Threads, ZGC |
| **Maven** | 3.9+ | ✅ | Herramienta build |
| **PostgreSQL** | 16+ | ✅ | Extensión `pgvector` requerida |
| **Redis** | 6+ | ✅ | Caché/Bloqueo distribuido/Enrutamiento mensajes |
| **Elasticsearch** | 8.x | ✅ | Tokenizador chino IK |
| **Ollama** | latest | ✅ | Modelo Embedding |
| **MinIO** | latest | ✅ | Almacenamiento objetos |

---

## 🚀 Inicio Rápido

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
# Documentación API: http://localhost:9527/doc.html
```

**Cuenta predeterminada:** `admin` / `admin123` (Super Administrador)

## 🤝 Contribuir · 📄 Licencia

PRs bienvenidos. Bajo licencia [MIT](LICENSE).

<p align="center"><sub>Made with ❤️ by the Diting team</sub></p>
