## 示例

### 输入文本
"Spring Boot 是由 Pivotal 团队开发的 Java 框架，它简化了基于 Spring 的应用开发。Rod Johnson 在 2003 年创建了 Spring 框架。"

### 输出
\{
  "entities": [
    \{"name": "Spring Boot", "type": "Framework"\},
    \{"name": "Pivotal", "type": "Organization"\},
    \{"name": "Java", "type": "Technology"\},
    \{"name": "Rod Johnson", "type": "Person"\},
    \{"name": "Spring框架", "type": "Framework"\}
  ],
  "triples": [
    \{"head": "Spring Boot", "headType": "Framework", "relation": "developed_by", "tail": "Pivotal", "tailType": "Organization", "confidence": 0.95\},
    \{"head": "Spring Boot", "headType": "Framework", "relation": "is_a", "tail": "Java框架", "tailType": "Concept", "confidence": 0.9\},
    \{"head": "Rod Johnson", "headType": "Person", "relation": "created", "tail": "Spring框架", "tailType": "Framework", "confidence": 0.95\}
  ]
\}

---

## 现在请处理以下文本

文档来源: {sourceDoc}
片段编号: {chunkIndex}

### 待抽取文本
{chunkText}

### 请输出 JSON（不要输出其他任何内容）
