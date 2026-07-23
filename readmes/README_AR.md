<div align="center">

[![Java 21](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot 4.1](https://img.shields.io/badge/Spring_Boot-4.1.0-6DB33F?style=flat-square&logo=springboot&logoColor=white)](https://spring.io/)
[![Sa-Token](https://img.shields.io/badge/SaToken-1.45.0-00B4D2?style=flat-square)](https://sa-token.cc/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16+-4169E1?style=flat-square&logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Apache Tika 4](https://img.shields.io/badge/Tika-4.0-8B4513?style=flat-square)](https://tika.apache.org/)
[![License MIT](https://img.shields.io/badge/الترخيص-MIT-yellow?style=flat-square)](LICENSE)

</div>

<br>

<h1 align="center">Diting AI</h1>

<p align="center">
  <strong>منصة معرفة ذكية مؤسسية RAG + AI Agent مبنية على RuoYi-Vue-Plus 6.0</strong>
</p>

<p align="center">
  دمج إدارة الواجهة الخلفية المؤسسية مع تقنية التوليد المعزز بالاسترجاع RAG · كل إجابة مبنية على أدلة
</p>

<p align="center">
  <a href="#-نظرة-عامة">نظرة عامة</a> ·
  <a href="#-الهندسة-المعمارية">الهندسة</a> ·
  <a href="#-أبرز-الميزات">الميزات</a> ·
  <a href="#-مقارنة-rag">مقارنة RAG</a> ·
  <a href="#-المتطلبات">المتطلبات</a> ·
  <a href="#-بداية-سريعة">بداية سريعة</a> ·
  <a href="#-التكوين">التكوين</a> ·
  <a href="#-هيكل-المشروع">الهيكل</a>
</p>

---

## 📖 نظرة عامة

**Diting AI** هو التكامل العميق بين **RuoYi-Vue-Plus 6.0** و **محرك المعرفة Diting RAG المطور ذاتياً**:

| المصدر | القدرات |
|----------|-----------|
| **RuoYi-Vue-Plus 6.0** | الواجهة الخلفية المؤسسية: RBAC (مستخدمين/أدوار/قوائم/أقسام)، مصادقة متعددة الأجهزة (JWT + إدارة العملاء)، صلاحيات/إخفاء/تشفير البيانات، مولد الأكواد، إدارة ملفات OSS، قفل موزع/Idempotency، جدولة مهام موزعة (SnailJob)، مراسلة موحدة SSE/WebSocket، سير العمل (Warm-Flow)، إطار صلاحيات Sa-Token، مراقبة Spring Boot Admin |
| **Diting RAG المطور ذاتياً** | قاعدة معرفة ذكاء اصطناعي: تحليل متعدد التنسيقات (Tika 1000+ تنسيق)، تحميل مجزأ/قابل للاستئناف، خط أنابيب ETL غير متزامن (تحليل→تجزئة→توجيه→فهرسة)، بحث هجين (دلالي PGVector + كلمات مفتاحية ES + دمج RRF)، تخطيط استعلام LLM + تقييم الأدلة 4 مستويات، مساعد ReactAgent، ضغط ذاكرة قصيرة المدى 3 مستويات، محادثة SSE متدفقة، تتبع الاستشهادات |

### مجموعة التقنيات

| الطبقة | التقنية | الإصدار |
|------|------|------|
| **اللغة** | Java | **21** |
| **الإطار** | Spring Boot | **4.1.0** |
| **ORM** | MyBatis-Plus | 3.5.16 |
| **المصادقة** | Sa-Token (JWT) | 1.45.0 |
| **قاعدة البيانات** | PostgreSQL + pgvector | 16+ |
| **الذاكرة المؤقتة** | Redis + Redisson | 7+ / 4.6.1 |
| **البحث** | Elasticsearch | 8.x |
| **التخزين** | MinIO | متوافق مع S3 |
| **دردشة AI** | Spring AI OpenAI (DeepSeek) | 2.0.0 |
| **تضمين AI** | Spring AI Ollama (bge-small-zh) | 2.0.0 |
| **مخزن المتجهات** | PGVector (HNSW + COSINE) | 512 بعد |
| **تحليل المستندات** | Apache Tika 4.0 | 1000+ تنسيق |
| **خادم الويب** | Jetty (مبني على Netty) | — |
| **أداة البناء** | Maven | 3.9+ |

---

## 🏗️ الهندسة المعمارية للنظام

```mermaid
graph TB
    subgraph Frontend
        A[Vue 3 SPA<br/>Element Plus + Pinia]
    end
    subgraph Gateway
        B[مصادقة Sa-Token JWT<br/>تشفير API RSA/AES<br/>حماية XSS/الطلبات المكررة]
    end
    subgraph إدارة RuoYi
        C1[إدارة النظام<br/>مستخدم/دور/قائمة/قسم]
        C2[مراقبة النظام<br/>مستخدمين متصلين/سجلات/مراقبة الخدمات]
        C3[أدوات النظام<br/>مولد أكواد/منشئ نماذج]
    end
    subgraph محرك Diting RAG المطور ذاتياً
        D1[تعاون جماعي<br/>دعوة/موافقة/إدارة أعضاء]
        D2[إدارة مستندات<br/>تحميل مجزأ/خط أنابيب ETL]
        D3[أسئلة وأجوبة معرفية<br/>تخطيط/بحث هجين/تقييم أدلة]
        D4[مساعد AI<br/>ReactAgent/تدفق SSE/ذاكرة قصيرة]
    end
    subgraph البيانات ومحركات البحث
        E1[(PostgreSQL + pgvector<br/>فهرس متجهات HNSW)]
        E2[(Redis<br/>ذاكرة مؤقتة/قفل موزع<br/>توجيه رسائل SSE)]
        E3[(Elasticsearch<br/>محلل IK<br/>بحث كلمات BM25)]
        E4[(MinIO<br/>تخزين كائنات<br/>حفظ المستندات)]
    end
    subgraph طبقة نماذج AI
        F1[DeepSeek<br/>نموذج الدردشة]
        F2[Ollama<br/>bge-small-zh-v1.5<br/>نموذج التضمين]
    end
    A --> B
    B --> C1 & C2 & C3 & D1 & D2 & D3 & D4
    D2 --> E4
    D2 -.->|مشغل غير متزامن Spring Event| D2
    D3 --> E1 & E3 & F1
    D4 --> D3 & F1
    D2 --> E1 & E3
    D2 --> F2
```

---

## 🔥 أبرز الميزات

### قدرات RuoYi-Vue-Plus المؤسسية

<table>
<tr><td width="50%">

**🔐 الأمان والمصادقة**
- **JWT رمز مزدوج**: Access Token + Refresh Token (Cookie httpOnly + تدوير قاعدة البيانات)
- **تشفير هجين RSA/AES**: مفتاح ديناميكي لكل طلب، حماية MITM
- **صلاحيات Sa-Token**: تعبيرات معقدة (AND/OR)، 2FA، HttpBasic
- **صلاحيات البيانات**: إضافة MyBatis-Plus، اعتراض شفاف
- **إخفاء + تشفير**: قائم على التعليقات التوضيحية، AES/RSA/SM2/SM4
- **حماية XSS** + **تصفية مكررة** + **قائمة IP سوداء**

</td><td width="50%">

**🛠️ وظائف إدارية جاهزة للاستخدام**
- **إدارة النظام**: مستخدمين/أدوار/قوائم/أقسام/مناصب/قواميس/معلمات/إشعارات
- **مراقبة النظام**: متصلين/سجلات تدقيق/سجلات دخول/مراقبة خدمات/ذاكرة مؤقتة
- **أدوات النظام**: مولد أكواد متعدد قواعد البيانات/إدارة ملفات OSS/منشئ نماذج
- **تكامل خارجي**: JustAuth (WeChat/QQ/DingTalk/GitHub، 15+ منصة)
- **مراسلة**: وضع مزدوج SSE/WebSocket، مزامنة جلسات موزعة
- **سير العمل**: محرك موافقة Warm-Flow

</td></tr>
</table>

### قدرات AI لـ Diting RAG المطور ذاتياً

<table>
<tr><td width="50%">

**🤖 محرك محادثة الوكيل الذكي**
- **ReactAgent**: "تفكير→استدعاء أداة→توليد رد"
- **وضع مزدوج**: CHAT / KB_SEARCH، تبديل ديناميكي في نفس الجلسة
- **تنسيق الأدوات**: الوكيل يقرر ذاتياً استدعاء أداة البحث
- **مخرجات SSE متدفقة**: دفع رمز برمز، إزالة تكرار + احتياطي
- **ذاكرة قصيرة 3 مستويات**: ذاكرة جلسة → ملخص مضغوط → اقتطاع وقت التشغيل

</td><td width="50%">

**🔍 خط أنابيب RAG الكامل**
- **تحليل المستندات**: Tika 4.0، 1000+ تنسيق (PDF/Word/Excel/PPT/HTML/RTF/EPUB...)
- **ETL غير متزامن**: Spring Event + @Async + @Retryable، 7 خطوات آلية
- **بحث هجين**: PGVector (دلالي) + ES (كلمات مفتاحية)، دمج RRF
- **تخطيط استعلام**: LLM يختار DIRECT/REWRITE/DECOMPOSE تلقائياً
- **تقييم أدلة 4 مستويات**: NONE→WEAK→PARTIAL→SUFFICIENT، يرفض غير المعروف
- **تتبع الاستشهادات**: كل إجابة مع مقاطع مصدر، أسماء مستندات، درجات صلة

</td></tr>
</table>

---

## 🆚 مقارنة RAG والمزايا

| البعد | LangChain/LlamaIndex | Dify/FastGPT | Diting RAG المطور ذاتياً |
|------|----------------------|----------------|-----------------|
| **الموقع** | إطار Python | منصة Low-code | **منصة Java مؤسسية كاملة** |
| **النشر** | خدمات ذاتية البناء | SaaS/Docker | **مدمج في إدارة RuoYi** |
| **الصلاحيات** | لا/ذاتية البناء | مساحة عمل أساسية | **RBAC 3 مستويات + عزل مجموعات + JWT مزدوج** |
| **تنسيقات المستندات** | إضافات محمل (10-50) | PDF/Word/MD (~10) | **Tika 4.0، 1000+ تنسيق** |
| **استراتيجية البحث** | متمركز حول المتجهات | متجه+كلمة (أساسي) | **تخطيط LLM → قناة مزدوجة → RRF → تجميع → نافذة** |
| **تقييم الأدلة** | لا/درجات | لا | **4 مستويات (NONE→WEAK→PARTIAL→SUFFICIENT)** |
| **محادثة AI** | سلسلة يدوية | تدفقات محددة مسبقاً | **ReactAgent ذاتي القرار** |
| **إدارة السياق** | اقتطاع يدوي | نافذة ثابتة | **ضغط تدريجي 3 مستويات** |
| **معالجة غير متزامنة** | Celery/ذاتية | طابور مدمج | **Spring Event + @Async + @Retryable** |
| **قابلية الملاحظة** | لا/تحتاج دمج | تسجيل أساسي | **Spring Boot Admin + تدقيق + إحصائيات LLM** |
| **أمان البيانات** | لا | تشفير أساسي | **RSA/AES ديناميكي + إخفاء + تشفير مستوى الحقل** |
| **قابلية التوسع** | إضافات مخصصة | سوق محدود | **22 وحدة قابلة لإعادة الاستخدام** |

---

## 💻 المتطلبات

| المكون | الإصدار | مطلوب؟ | ملاحظات |
|------|---------|:---:|------|
| **JDK** | 21 | ✅ | Records, Virtual Threads, ZGC |
| **Maven** | 3.9+ | ✅ | أداة بناء |
| **PostgreSQL** | 16+ | ✅ | امتداد `pgvector` مطلوب |
| **Redis** | 6+ | ✅ | ذاكرة مؤقتة/قفل/توجيه |
| **Elasticsearch** | 8.x | ✅ | محلل IK الصيني |
| **Ollama** | أحدث | ✅ | نموذج التضمين |
| **MinIO** | أحدث | ✅ | تخزين كائنات |

---

## 🚀 بداية سريعة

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
# تهيئة قاعدة البيانات
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/postgres_diting_vue.sql
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/postgres_diting_job.sql
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/rag_schema.sql
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/rag_menu.sql
# تشغيل
cd Diting_AI_Api && mvn clean compile -DskipTests && mvn -pl diting-admin spring-boot:run
```

**الحساب الافتراضي:** `admin` / `admin123` (مسؤول)

## 🤝 المساهمة · 📄 الترخيص

نرحب بالمساهمات. مرخص بموجب [MIT](LICENSE).

<p align="center"><sub>Made with ❤️ by the Diting team</sub></p>
