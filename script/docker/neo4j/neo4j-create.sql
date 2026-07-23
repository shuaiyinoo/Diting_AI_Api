-- ===================================================
-- Diting-RAG Neo4j 知识图谱数据库初始化脚本
-- 用途：创建约束、索引等数据库结构
-- 执行方式：在 Neo4j Browser (http://localhost:7474) 中逐条执行
-- ===================================================

-- ===================================================
-- 1. 约束 (Constraints) —— 保证数据唯一性
-- ===================================================

-- 实体节点唯一约束（按 name + type + groupId 三元组去重）
CREATE CONSTRAINT entity_unique IF NOT EXISTS
FOR (e:Entity) REQUIRE (e.name, e.type, e.groupId) IS UNIQUE;

-- Chunk 节点唯一约束
CREATE CONSTRAINT chunk_unique IF NOT EXISTS
FOR (c:Chunk) REQUIRE c.id IS UNIQUE;

-- 文档节点唯一约束
CREATE CONSTRAINT document_unique IF NOT EXISTS
FOR (d:Document) REQUIRE d.id IS UNIQUE;

-- ===================================================
-- 2. 全文索引 (Fulltext Index) —— 支持实体模糊搜索
-- ===================================================

-- 实体名称全文索引（用于关键词搜索和实体匹配）
CREATE FULLTEXT INDEX entity_name_index IF NOT EXISTS
FOR (e:Entity) ON EACH [e.name, e.description];

-- ===================================================
-- 3. 验证创建结果
-- ===================================================

-- 查看所有约束
SHOW CONSTRAINTS;

-- 查看所有索引
SHOW INDEXES;

-- ===================================================
-- 4. 可选：创建向量索引（如需在 Neo4j 中做向量检索）
-- 注意：向量维度需与 Embedding 模型维度一致
-- ===================================================

CREATE VECTOR INDEX chunk_embedding_index IF NOT EXISTS
FOR (c:Chunk) ON (c.embedding)
OPTIONS {
  indexConfig: {
    `vector.dimensions`: 512,
    `vector.similarity_function`: 'cosine'
  }
};
