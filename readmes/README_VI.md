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
  <strong>Nền tảng Tri thức Thông minh Doanh nghiệp RAG + AI Agent dựa trên RuoYi-Vue-Plus 6.0</strong>
</p>

<p align="center">
  Tích hợp quản lý backend doanh nghiệp với công nghệ tạo tăng cường truy xuất RAG · Mọi câu trả lời đều có bằng chứng
</p>

<p align="center">
  <a href="#-tổng-quan">Tổng quan</a> ·
  <a href="#-kiến-trúc">Kiến trúc</a> ·
  <a href="#-điểm-nổi-bật">Điểm nổi bật</a> ·
  <a href="#-so-sánh-rag">So sánh RAG</a> ·
  <a href="#-yêu-cầu">Yêu cầu</a> ·
  <a href="#-bắt-đầu-nhanh">Bắt đầu nhanh</a> ·
  <a href="#-cấu-hình">Cấu hình</a> ·
  <a href="#-cấu-trúc">Cấu trúc</a>
</p>

---

## 📖 Tổng quan

**Diting AI** là sự tích hợp sâu giữa **RuoYi-Vue-Plus 6.0** và **công cụ tri thức Diting RAG tự phát triển**:

| Nguồn | Khả năng |
|----------|-----------|
| **RuoYi-Vue-Plus 6.0** | Backend doanh nghiệp: RBAC (Người dùng/Vai trò/Menu/Phòng ban), Xác thực đa thiết bị (JWT + Quản lý client), Quyền dữ liệu/Che giấu/Mã hóa, Trình tạo mã, Quản lý tệp OSS, Khóa phân tán/Idempotency, Lập lịch tác vụ phân tán (SnailJob), Nhắn tin hợp nhất SSE/WebSocket, Luồng công việc (Warm-Flow), Khung quyền Sa-Token, Giám sát Spring Boot Admin |
| **Diting RAG tự phát triển** | Cơ sở tri thức AI: Phân tích đa định dạng (Tika 1000+ định dạng), Tải lên phân mảnh/Tiếp tục, Pipeline ETL bất đồng bộ (Phân tích→Phân mảnh→Vector hóa→Lập chỉ mục), Tìm kiếm lai (Ngữ nghĩa PGVector + Từ khóa ES + Hợp nhất RRF), Lập kế hoạch truy vấn LLM + Đánh giá bằng chứng 4 cấp, Trợ lý ReactAgent, Nén bộ nhớ ngắn hạn 3 cấp, Chat streaming SSE, Truy xuất trích dẫn |

### Ngăn xếp Công nghệ

| Tầng | Công nghệ | Phiên bản |
|------|------|------|
| **Ngôn ngữ** | Java | **21** |
| **Khung** | Spring Boot | **4.1.0** |
| **ORM** | MyBatis-Plus | 3.5.16 |
| **Xác thực** | Sa-Token (JWT) | 1.45.0 |
| **Cơ sở dữ liệu** | PostgreSQL + pgvector | 16+ |
| **Bộ nhớ đệm** | Redis + Redisson | 7+ / 4.6.1 |
| **Tìm kiếm** | Elasticsearch | 8.x |
| **Lưu trữ** | MinIO | Tương thích S3 |
| **Chat AI** | Spring AI OpenAI (DeepSeek) | 2.0.0 |
| **Embedding AI** | Spring AI Ollama (bge-small-zh) | 2.0.0 |
| **Kho vector** | PGVector (HNSW + COSINE) | 512 chiều |
| **Phân tích tài liệu** | Apache Tika 4.0 | 1000+ định dạng |
| **Máy chủ Web** | Jetty (dựa trên Netty) | — |
| **Công cụ build** | Maven | 3.9+ |

---

## 🏗️ Kiến trúc Hệ thống

```mermaid
graph TB
    subgraph Frontend
        A[Vue 3 SPA<br/>Element Plus + Pinia]
    end
    subgraph Gateway
        B[Xác thực Sa-Token JWT<br/>Mã hóa API RSA/AES<br/>Bảo vệ XSS/Yêu cầu trùng lặp]
    end
    subgraph Quản trị RuoYi
        C1[Quản lý hệ thống<br/>Người dùng/Vai trò/Menu/Phòng ban]
        C2[Giám sát hệ thống<br/>Người dùng online/Nhật ký/Giám sát dịch vụ]
        C3[Công cụ hệ thống<br/>Trình tạo mã/Trình tạo biểu mẫu]
    end
    subgraph Công cụ Diting RAG tự phát triển
        D1[Cộng tác nhóm<br/>Mời/Phê duyệt/Quản lý thành viên]
        D2[Quản lý tài liệu<br/>Tải lên phân mảnh/Pipeline ETL]
        D3[Hỏi đáp Tri thức<br/>Lập kế hoạch/Tìm kiếm lai/Đánh giá bằng chứng]
        D4[Trợ lý AI<br/>ReactAgent/Streaming SSE/Bộ nhớ ngắn hạn]
    end
    subgraph Dữ liệu và Công cụ tìm kiếm
        E1[(PostgreSQL + pgvector<br/>Chỉ mục vector HNSW)]
        E2[(Redis<br/>Bộ nhớ đệm/Khóa phân tán<br/>Định tuyến SSE)]
        E3[(Elasticsearch<br/>Tokenizer IK<br/>Tìm kiếm từ khóa BM25)]
        E4[(MinIO<br/>Lưu trữ đối tượng<br/>Lưu trữ tài liệu)]
    end
    subgraph Tầng mô hình AI
        F1[DeepSeek<br/>Mô hình Chat]
        F2[Ollama<br/>bge-small-zh-v1.5<br/>Mô hình Embedding]
    end
    A --> B
    B --> C1 & C2 & C3 & D1 & D2 & D3 & D4
    D2 --> E4
    D2 -.->|Kích hoạt bất đồng bộ Spring Event| D2
    D3 --> E1 & E3 & F1
    D4 --> D3 & F1
    D2 --> E1 & E3
    D2 --> F2
```

---

## 🔥 Điểm nổi bật

### Khả năng doanh nghiệp RuoYi-Vue-Plus

<table>
<tr><td width="50%">

**🔐 Bảo mật và Xác thực**
- **JWT Token Kép**: Access Token + Refresh Token (Cookie httpOnly + Xoay vòng CSDL)
- **Mã hóa lai RSA/AES**: Khóa động mỗi yêu cầu, bảo vệ MITM
- **Quyền Sa-Token**: Biểu thức phức tạp (AND/OR), 2FA, HttpBasic
- **Quyền dữ liệu**: Plugin MyBatis-Plus, chặn trong suốt
- **Che giấu + Mã hóa**: Dựa trên chú thích, AES/RSA/SM2/SM4
- **Bảo vệ XSS** + **Lọc trùng lặp** + **Danh sách đen IP**

</td><td width="50%">

**🛠️ Chức năng quản trị sẵn sàng**
- **Quản lý hệ thống**: Người dùng/Vai trò/Menu/Phòng ban/Chức vụ/Từ điển/Tham số/Thông báo
- **Giám sát hệ thống**: Online/Nhật ký kiểm toán/Nhật ký đăng nhập/Giám sát dịch vụ/Bộ nhớ đệm
- **Công cụ hệ thống**: Trình tạo mã đa CSDL/Quản lý tệp OSS/Trình tạo biểu mẫu
- **Tích hợp bên thứ ba**: JustAuth (WeChat/QQ/DingTalk/GitHub, 15+ nền tảng)
- **Nhắn tin**: Chế độ kép SSE/WebSocket, đồng bộ phiên phân tán
- **Luồng công việc**: Công cụ phê duyệt Warm-Flow

</td></tr>
</table>

### Khả năng AI Diting RAG tự phát triển

<table>
<tr><td width="50%">

**🤖 Công cụ hội thoại Tác tử AI**
- **ReactAgent**: "Suy nghĩ→Gọi công cụ→Tạo phản hồi"
- **Chế độ kép**: CHAT / KB_SEARCH, chuyển đổi động trong cùng phiên
- **Điều phối công cụ**: Tác tử tự quyết định có gọi công cụ tìm kiếm không
- **Đầu ra streaming SSE**: Đẩy từng token, khử trùng lặp delta + dự phòng
- **Bộ nhớ ngắn hạn 3 cấp**: Bộ nhớ phiên → Tóm tắt gọn → Cắt bớt runtime

</td><td width="50%">

**🔍 Pipeline RAG đầy đủ**
- **Phân tích tài liệu**: Tika 4.0, 1000+ định dạng (PDF/Word/Excel/PPT/HTML/RTF/EPUB...)
- **Pipeline ETL bất đồng bộ**: Spring Event + @Async + @Retryable, tự động 7 bước
- **Tìm kiếm lai**: PGVector (ngữ nghĩa) + ES (từ khóa), hợp nhất RRF
- **Lập kế hoạch truy vấn**: LLM tự chọn DIRECT/REWRITE/DECOMPOSE
- **Đánh giá bằng chứng 4 cấp**: NONE→WEAK→PARTIAL→SUFFICIENT, từ chối khi không rõ
- **Truy xuất trích dẫn**: Mỗi câu trả lời kèm đoạn nguồn, tên tài liệu, điểm liên quan

</td></tr>
</table>

---

## 🆚 So sánh RAG và ưu thế

| Chiều | LangChain/LlamaIndex | Dify/FastGPT | Diting RAG tự phát triển |
|------|----------------------|----------------|-----------------|
| **Định vị** | Framework Python | Nền tảng low-code | **Full-stack Java doanh nghiệp** |
| **Triển khai** | Tự xây dựng dịch vụ | SaaS/Docker | **Tích hợp trong quản trị RuoYi** |
| **Quyền hạn** | Không/Tự xây dựng | Workspace cơ bản | **RBAC 3 cấp + Cô lập nhóm + JWT token kép** |
| **Định dạng** | Plugin loader (10-50) | PDF/Word/MD (~10) | **Tika 4.0, 1000+ định dạng** |
| **Chiến lược tìm kiếm** | Tập trung vector | Vector+Từ khóa (cơ bản) | **Lập kế hoạch LLM → Kênh đôi → RRF → Cụm → Cửa sổ** |
| **Đánh giá bằng chứng** | Không/Điểm số | Không | **4 cấp (NONE→WEAK→PARTIAL→SUFFICIENT)** |
| **Hội thoại AI** | Chuỗi thủ công | Luồng định sẵn | **ReactAgent tự chủ** |
| **Quản lý ngữ cảnh** | Cắt bớt thủ công | Cửa sổ cố định | **Nén tiến bộ 3 cấp** |
| **Xử lý bất đồng bộ** | Celery/Tự xây dựng | Hàng đợi tích hợp | **Spring Event + @Async + @Retryable** |
| **Khả năng quan sát** | Không/Cần tích hợp | Ghi log cơ bản | **Spring Boot Admin + Kiểm toán + Thống kê LLM** |
| **Bảo mật dữ liệu** | Không | Mã hóa cơ bản | **RSA/AES động + Che giấu + Mã hóa cấp trường** |
| **Khả năng mở rộng** | Plugin tùy chỉnh | Marketplace hạn chế | **22 mô-đun tái sử dụng** |

---

## 💻 Yêu cầu

| Thành phần | Phiên bản | Bắt buộc? | Ghi chú |
|------|---------|:---:|------|
| **JDK** | 21 | ✅ | Records, Virtual Threads, ZGC |
| **Maven** | 3.9+ | ✅ | Công cụ build |
| **PostgreSQL** | 16+ | ✅ | Cần mở rộng `pgvector` |
| **Redis** | 6+ | ✅ | Bộ nhớ đệm/Khóa/Định tuyến |
| **Elasticsearch** | 8.x | ✅ | Tokenizer tiếng Trung IK |
| **Ollama** | mới nhất | ✅ | Mô hình Embedding |
| **MinIO** | mới nhất | ✅ | Lưu trữ đối tượng |

---

## 🚀 Bắt đầu nhanh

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
# Khởi tạo CSDL
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/postgres_diting_vue.sql
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/postgres_diting_job.sql
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/rag_schema.sql
psql -h localhost -U postgres -d diting_ai -f script/sql/postgres/rag_menu.sql
# Khởi động
cd Diting_AI_Api && mvn clean compile -DskipTests && mvn -pl diting-admin spring-boot:run
```

**Tài khoản mặc định:** `admin` / `admin123` (Quản trị viên)

## 🤝 Đóng góp · 📄 Giấy phép

Hoan nghênh PR. Giấy phép [MIT](LICENSE).

<p align="center"><sub>Made with ❤️ by the Diting team</sub></p>
