# Neo4j 知识图谱数据库部署指南

> Diting-RAG 项目 Neo4j 知识图谱模块的 Docker 部署与初始化

---

## 目录

- [1. 快速开始](#1-快速开始)
- [2. 目录结构](#2-目录结构)
- [3. 部署步骤](#3-部署步骤)
- [4. 初始化数据库](#4-初始化数据库)
- [5. 连通性测试](#5-连通性测试)
- [6. 应用配置](#6-应用配置)
- [7. 常见问题](#7-常见问题)

---

## 1. 快速开始

```bash
# 进入目录
cd script/docker/neo4j

# 创建数据目录
mkdir -p data logs plugins

# 启动 Neo4j
docker-compose up -d

# 查看启动日志 (首次启动需要等待 30-60 秒)
docker logs -f diting-neo4j
```

---

## 2. 目录结构

```
script/docker/neo4j/
├── docker-compose.yml    # Docker Compose 配置文件
├── neo4j-create.sql      # 数据库初始化脚本 (约束 + 索引)
├── data/                 # 数据持久化目录 (自动创建)
├── logs/                 # 日志目录 (自动创建)
├── plugins/              # 插件目录 (自动创建)
└── README.md             # 本文件
```

---

## 3. 部署步骤

### 3.1 前置要求

- Docker Engine >= 20.10
- Docker Compose >= 2.0
- 可用内存 >= 4GB
- 可用磁盘空间 >= 10GB

### 3.2 启动服务

```bash
cd script/docker/neo4j

# 创建必要目录
mkdir -p data logs plugins

# 启动 Neo4j (后台模式)
docker-compose up -d

# 查看容器状态
docker-compose ps
```

### 3.3 查看启动日志

```bash
# 实时查看日志
docker logs -f diting-neo4j

# 看到以下输出表示启动成功：
# Bolt enabled on 0.0.0.0:7687.
# Remote interface available at http://localhost:7474/
```

### 3.4 停止/重启服务

```bash
# 停止
docker-compose down

# 重启
docker-compose restart

# 停止并删除数据 (谨慎使用!)
# docker-compose down -v
```

---

## 4. 初始化数据库

### 4.1 登录 Neo4j Browser

打开浏览器访问：**http://localhost:7474**

首次登录信息：
- **Username**: `neo4j`
- **Password**: `diting_neo4j_2026`

> 首次登录会要求修改密码，可以设置新密码或保持原密码。

### 4.2 执行初始化脚本

在 Neo4j Browser 中，依次执行 `neo4j-create.sql` 中的 Cypher 语句：

```cypher
-- 1. 创建实体唯一约束
CREATE CONSTRAINT entity_unique IF NOT EXISTS
FOR (e:Entity) REQUIRE (e.name, e.type, e.groupId) IS UNIQUE;

-- 2. 创建 Chunk 唯一约束
CREATE CONSTRAINT chunk_unique IF NOT EXISTS
FOR (c:Chunk) REQUIRE c.id IS UNIQUE;

-- 3. 创建 Document 唯一约束
CREATE CONSTRAINT document_unique IF NOT EXISTS
FOR (d:Document) REQUIRE d.id IS UNIQUE;

-- 4. 创建实体名称全文索引
CREATE FULLTEXT INDEX entity_name_index IF NOT EXISTS
FOR (e:Entity) ON EACH [e.name, e.description];
```

### 4.3 验证初始化结果

```cypher
-- 查看所有约束 (应看到 3 条)
SHOW CONSTRAINTS;

-- 查看所有索引 (应看到全文索引)
SHOW INDEXES;
```

---

## 5. 连通性测试

### 5.1 HTTP API 测试

```bash
# 测试连接
curl -u neo4j:diting_neo4j_2026 http://localhost:7474/db/neo4j/tx/commit \
  -H "Content-Type: application/json" \
  -d '{"statements":[{"statement":"RETURN db.version() AS version"}]}'
```

### 5.2 创建测试数据

在 Neo4j Browser 中执行：

```cypher
-- 创建测试三元组
CREATE (spring:Entity {name: "Spring Boot", type: "Framework", groupId: "1"})
CREATE (pivotal:Entity {name: "Pivotal", type: "Organization", groupId: "1"})
CREATE (rod:Entity {name: "Rod Johnson", type: "Person", groupId: "1"})
CREATE (springFramework:Entity {name: "Spring框架", type: "Framework", groupId: "1"})

CREATE (spring)-[:DEVELOPED_BY {confidence: 0.95}]->(pivotal)
CREATE (spring)-[:BASED_ON {confidence: 0.9}]->(springFramework)
CREATE (rod)-[:CREATED {confidence: 0.95}]->(springFramework)

RETURN spring, pivotal, rod, springFramework;
```

### 5.3 查询测试

```cypher
-- 查询 Spring Boot 的关系
MATCH (s:Entity {name: "Spring Boot"})-[r]->(t:Entity)
RETURN s.name AS source, type(r) AS relation, t.name AS target, r.confidence AS confidence;

-- 查询所有实体
MATCH (e:Entity) RETURN e.name, e.type, e.mentionCount;

-- 清理测试数据 (如需)
// MATCH (n) DETACH DELETE n;
```

### 5.4 插件验证

```cypher
-- 验证 APOC 插件
RETURN apoc.version() AS apocVersion;

-- 验证 GDS 插件
RETURN gds.version() AS gdsVersion;
```

---

## 6. 应用配置

### 6.1 Spring Boot 配置 (application.yml)

```yaml
spring:
  neo4j:
    uri: bolt://localhost:7687
    authentication:
      username: neo4j
      password: diting_neo4j_2026
    pool:
      max-connection-pool-size: 20
      connection-acquisition-timeout: 30s

# GraphRAG 自定义配置
graphrag:
  neo4j:
    enabled: true
    max-depth: 2
    max-nodes: 30
    min-entity-score: 0.5
    extraction:
      enabled: true
      batch-size: 5
      max-retries: 3
    hybrid:
      vector-weight: 0.4
      keyword-weight: 0.3
      graph-weight: 0.3
```

### 6.2 Maven 依赖

```xml
<!-- Neo4j 图数据库 -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-neo4j</artifactId>
</dependency>
```

---

## 7. 常见问题

### Q1: 端口被占用

```bash
# 查看端口占用
lsof -i :7474
lsof -i :7687

# 修改 docker-compose.yml 中的端口映射
# ports:
#   - "7475:7474"   # 将主机端口改为 7475
#   - "7688:7687"   # 将主机端口改为 7688
```

### Q2: 容器启动失败

```bash
# 查看日志
docker logs diting-neo4j

# 常见原因：内存不足
# 解决：减小 heap 配置
# NEO4J_dbms_memory_heap_max__size=1G
```

### Q3: 首次登录要求修改密码

设置新密码后记住即可，并同步更新 `application.yml` 中的密码配置。

### Q4: APOC 插件未安装

```bash
# 进入容器检查
docker exec -it diting-neo4j ls /plugins/

# 重启容器
docker-compose restart
```

### Q5: 约束创建失败

```cypher
-- 检查是否已存在
SHOW CONSTRAINTS;

-- 删除已有约束重新创建
DROP CONSTRAINT entity_unique;
```

---

## 连接信息汇总

| 配置项 | 值 |
|--------|-----|
| Bolt URI | `bolt://localhost:7687` |
| HTTP URL | `http://localhost:7474` |
| 用户名 | `neo4j` |
| 密码 | `diting_neo4j_2026` |
| APOC 插件 | ✅ 已安装 |
| GDS 插件 | ✅ 已安装 |
