<div align="center">

[![Java 21](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot 4.1](https://img.shields.io/badge/Spring_Boot-4.1.0-6DB33F?style=flat-square&logo=springboot&logoColor=white)](https://spring.io/)
[![Sa-Token](https://img.shields.io/badge/SaToken-1.45.0-00B4D2?style=flat-square)](https://sa-token.cc/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16+-4169E1?style=flat-square&logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Apache Tika 4](https://img.shields.io/badge/Tika-4.0-8B4513?style=flat-square)](https://tika.apache.org/)
[![License MIT](https://img.shields.io/badge/Лицензия-MIT-yellow?style=flat-square)](LICENSE)

</div>

<br>

<h1 align="center">Diting AI</h1>

<p align="center">
  <strong>Корпоративная интеллектуальная платформа знаний RAG + AI Agent на базе RuoYi-Vue-Plus 6.0</strong>
</p>

<p align="center">
  Интеграция корпоративного бэкенд-управления с технологией генерации с дополненной выборкой RAG · Каждый ответ основан на доказательствах
</p>

<p align="center">
  <a href="#-обзор">Обзор</a> ·
  <a href="#-архитектура">Архитектура</a> ·
  <a href="#-ключевые-возможности">Возможности</a> ·
  <a href="#-сравнение-rag">Сравнение RAG</a> ·
  <a href="#-требования">Требования</a> ·
  <a href="#-быстрый-старт">Быстрый старт</a> ·
  <a href="#-конфигурация">Конфигурация</a> ·
  <a href="#-структура">Структура</a>
</p>

---

## 📖 Обзор

**Diting AI** — глубокая интеграция **RuoYi-Vue-Plus 6.0** с **собственным движком знаний Diting RAG**:

| Источник | Возможности |
|----------|-----------|
| **RuoYi-Vue-Plus 6.0** | Корпоративный бэкенд: RBAC (Пользователи/Роли/Меню/Отделы), Многоустройственная аутентификация (JWT + Управление клиентами), Права доступа/Маскирование/Шифрование данных, Генератор кода, Управление файлами OSS, Распределённая блокировка/Идемпотентность, Распределённое планирование задач (SnailJob), Унифицированный обмен сообщениями SSE/WebSocket, Рабочий процесс (Warm-Flow), Фреймворк прав Sa-Token, Мониторинг Spring Boot Admin |
| **Собственный Diting RAG** | База знаний ИИ: Многоформатный парсинг (Tika 1000+ форматов), Фрагментированная/Возобновляемая загрузка, Асинхронный ETL конвейер (Парсинг→Фрагментация→Векторизация→Индексация), Гибридный поиск (Семантика PGVector + Ключевые слова ES + Слияние RRF), Планирование запросов LLM + 4-уровневая оценка доказательств, Ассистент ReactAgent, 3-уровневое сжатие кратковременной памяти, Потоковый чат SSE, Отслеживание цитирования |

### Стек технологий

| Уровень | Технология | Версия |
|------|------|------|
| **Язык** | Java | **21** |
| **Фреймворк** | Spring Boot | **4.1.0** |
| **ORM** | MyBatis-Plus | 3.5.16 |
| **Аутентификация** | Sa-Token (JWT) | 1.45.0 |
| **База данных** | PostgreSQL + pgvector | 16+ |
| **Кэш** | Redis + Redisson | 7+ / 4.6.1 |
| **Поиск** | Elasticsearch | 8.x |
| **Хранилище** | MinIO | S3-совместимое |
| **ИИ Чат** | Spring AI OpenAI (DeepSeek) | 2.0.0 |
| **ИИ Эмбеддинг** | Spring AI Ollama (bge-small-zh) | 2.0.0 |
| **Векторное хранилище** | PGVector (HNSW + COSINE) | 512-мерное |
| **Парсинг документов** | Apache Tika 4.0 | 1000+ форматов |
| **Веб-сервер** | Jetty (на базе Netty) | — |
| **Сборка** | Maven | 3.9+ |

---

## 🏗️ Архитектура системы

```mermaid
graph TB
    subgraph Frontend
        A[Vue 3 SPA<br/>Element Plus + Pinia]
    end
    subgraph Gateway
        B[Аутентификация Sa-Token JWT<br/>Шифрование API RSA/AES<br/>Защита XSS/Дублирующиеся запросы]
    end
    subgraph Администрирование RuoYi
        C1[Управление системой<br/>Пользователь/Роль/Меню/Отдел]
        C2[Мониторинг системы<br/>Онлайн-пользователи/Аудит/Монитор служб]
        C3[Инструменты системы<br/>Генератор кода/Конструктор форм]
    end
    subgraph Собственный движок Diting RAG
        D1[Групповая работа<br/>Приглашение/Утверждение/Управление]
        D2[Управление документами<br/>Фрагментированная загрузка/ETL конвейер]
        D3[Вопросы и ответы<br/>Планирование/Гибридный поиск/Оценка]
        D4[ИИ-Ассистент<br/>ReactAgent/SSE Поток/Краткая память]
    end
    subgraph Данные и поисковые системы
        E1[(PostgreSQL + pgvector<br/>Векторный индекс HNSW)]
        E2[(Redis<br/>Кэш/Блокировка<br/>Маршрутизация SSE)]
        E3[(Elasticsearch<br/>Токенизатор IK<br/>Поиск BM25)]
        E4[(MinIO<br/>Хранилище объектов<br/>Хранение документов)]
    end
    subgraph Уровень моделей ИИ
        F1[DeepSeek<br/>Чат-модель]
        F2[Ollama<br/>bge-small-zh-v1.5<br/>Модель эмбеддинга]
    end
    A --> B
    B --> C1 & C2 & C3 & D1 & D2 & D3 & D4
    D2 --> E4
    D2 -.->|Асинхронный триггер Spring Event| D2
    D3 --> E1 & E3 & F1
    D4 --> D3 & F1
    D2 --> E1 & E3
    D2 --> F2
```

---

## 🔥 Ключевые возможности

### Корпоративные возможности RuoYi-Vue-Plus

<table>
<tr><td width="50%">

**🔐 Безопасность и аутентификация**
- **JWT Двойной токен**: Access Token + Refresh Token (httpOnly Cookie + Ротация БД)
- **Гибридное шифрование RSA/AES**: Динамический ключ на каждый запрос
- **Права Sa-Token**: Сложные выражения (AND/OR), 2FA, HttpBasic
- **Права доступа к данным**: Плагин MyBatis-Plus, прозрачный перехват
- **Маскирование + Шифрование**: На основе аннотаций, AES/RSA/SM2/SM4
- **Защита XSS** + **Фильтрация дубликатов** + **Чёрный список IP**

</td><td width="50%">

**🛠️ Готовые функции администрирования**
- **Управление системой**: Пользователи/Роли/Меню/Отделы/Должности/Словари/Параметры/Уведомления
- **Мониторинг системы**: Онлайн-пользователи/Аудит/Логи входа/Монитор служб/Кэш
- **Инструменты**: Генератор кода/Управление файлами OSS/Конструктор форм
- **Интеграции**: JustAuth (WeChat/QQ/DingTalk/GitHub, 15+ платформ)
- **Сообщения**: SSE/WebSocket двойной режим, распределённая синхронизация сессий
- **Рабочий процесс**: Движок утверждения Warm-Flow

</td></tr>
</table>

### Возможности ИИ собственного Diting RAG

<table>
<tr><td width="50%">

**🤖 Движок диалога ИИ-Агента**
- **ReactAgent**: «Думать→Вызвать инструмент→Сгенерировать ответ»
- **Двойной режим**: CHAT / KB_SEARCH, динамическое переключение в сессии
- **Оркестрация инструментов**: Агент автономно решает, вызывать ли поиск
- **Потоковый вывод SSE**: Отправка токен за токеном, дедупликация дельты
- **3-уровневая краткая память**: Память сессии → Компактное резюме → Усечение

</td><td width="50%">

**🔍 Полный конвейер RAG**
- **Парсинг документов**: Tika 4.0, 1000+ форматов (PDF/Word/Excel/PPT/HTML/RTF/EPUB...)
- **Асинхронный ETL**: Spring Event + @Async + @Retryable, 7 шагов
- **Гибридный поиск**: PGVector (семантика) + ES (ключевые слова), слияние RRF
- **Планирование запросов**: LLM выбирает DIRECT/REWRITE/DECOMPOSE
- **4-уровневая оценка**: NONE→WEAK→PARTIAL→SUFFICIENT, отказ при неизвестном
- **Отслеживание цитат**: Каждый ответ с исходными фрагментами, именами, оценками

</td></tr>
</table>

---

## 🆚 Сравнение RAG и преимущества

| Параметр | LangChain/LlamaIndex | Dify/FastGPT | Собственный Diting RAG |
|------|----------------------|----------------|-----------------|
| **Позиционирование** | Python фреймворк | Low-code платформа | **Java корпоративный full-stack** |
| **Развёртывание** | Самостоятельная сборка | SaaS/Docker | **Встроен в админку RuoYi** |
| **Права** | Нет/самостоятельно | Базовое рабочее пространство | **RBAC 3 уровня + Изоляция групп + JWT двойной токен** |
| **Форматы** | Плагины-загрузчики (10-50) | PDF/Word/MD (~10) | **Tika 4.0, 1000+ форматов** |
| **Стратегия поиска** | Векторный | Вектор+Ключевые слова | **LLM Планирование → Двойной канал → RRF → Кластер → Окно** |
| **Оценка доказательств** | Нет/Оценки | Нет | **4 уровня (NONE→WEAK→PARTIAL→SUFFICIENT)** |
| **ИИ-Диалог** | Ручная цепочка | Предустановленные потоки | **ReactAgent автономный** |
| **Контекст** | Ручное усечение | Фиксированное окно | **Прогрессивное сжатие 3 уровня** |
| **Асинхронность** | Celery/самостоятельно | Встроенная очередь | **Spring Event + @Async + @Retryable** |
| **Наблюдаемость** | Нет/нужна интеграция | Базовое логирование | **Spring Boot Admin + Аудит + Статистика LLM** |
| **Безопасность** | Нет | Базовое шифрование | **RSA/AES динамическое + Маскирование + Шифрование полей** |
| **Расширяемость** | Пользовательские плагины | Ограниченный маркетплейс | **22 переиспользуемых модуля** |

---

## 💻 Требования

| Компонент | Версия | Обязательно? | Примечания |
|------|---------|:---:|------|
| **JDK** | 21 | ✅ | Records, Virtual Threads, ZGC |
| **Maven** | 3.9+ | ✅ | Инструмент сборки |
| **PostgreSQL** | 16+ | ✅ | Расширение `pgvector` |
| **Redis** | 6+ | ✅ | Кэш/Блокировка/Маршрутизация |
| **Elasticsearch** | 8.x | ✅ | Токенизатор IK |
| **Ollama** | последняя | ✅ | Модель эмбеддинга |
| **MinIO** | последняя | ✅ | Хранилище объектов |

---

## 🚀 Быстрый старт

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
# Инициализация БД
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/postgres_diting_vue.sql
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/postgres_diting_job.sql
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/rag_schema.sql
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/rag_menu.sql
# Запуск
cd Diting_AI_Api && mvn clean compile -DskipTests && mvn -pl diting-admin spring-boot:run
```

**Учётная запись по умолчанию:** `admin` / `admin123` (Супер Администратор)

## 🤝 Вклад · 📄 Лицензия

Приветствуются PR. Лицензия [MIT](LICENSE).

<p align="center"><sub>Made with ❤️ by the Diting team</sub></p>
