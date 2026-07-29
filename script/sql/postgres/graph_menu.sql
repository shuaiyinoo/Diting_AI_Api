-- ===================================================
-- 知识图谱模块菜单初始化 SQL（PostgreSQL）
-- 依赖：sys_menu 表、sys_role_menu 表
-- 说明：
--   1. 创建「知识图谱」一级菜单目录（顶级，与 RAG知识库 平级）
--   2. 创建图谱总览、图谱问答、实体检索、图谱统计四个子菜单
--   3. 将所有菜单关联到超级管理员角色
-- ===================================================

-- 知识图谱目录（一级菜单）
insert into sys_menu values (1761500000000000010, '知识图谱', 0, 3, 'graph', null, '', 'N', 'Y', 'M', '0', '0', '', 'link', '', '', 1761000000000000103, 1761100000000000001, now(), null, null, '知识图谱目录');

-- 图谱总览
insert into sys_menu values (1761500000000000011, '图谱总览', 1761500000000000010, 1, 'explore', 'rag/graph/explore/GraphExplorerView', '', 'N', 'Y', 'C', '0', '0', 'rag:graph:explore', 'eye', '', '', 1761000000000000103, 1761100000000000001, now(), null, null, '图谱可视化探索菜单');

-- 图谱问答
insert into sys_menu values (1761500000000000012, '图谱问答', 1761500000000000010, 2, 'chat', 'rag/graph/chat/GraphChatView', '', 'N', 'Y', 'C', '0', '0', 'rag:graph:chat', 'message', '', '', 1761000000000000103, 1761100000000000001, now(), null, null, '图谱问答菜单');

-- 实体检索
insert into sys_menu values (1761500000000000013, '实体检索', 1761500000000000010, 3, 'entity', 'rag/graph/entity/EntityListView', '', 'N', 'Y', 'C', '0', '0', 'rag:graph:entity', 'search', '', '', 1761000000000000103, 1761100000000000001, now(), null, null, '图谱实体检索菜单');

-- 图谱统计
insert into sys_menu values (1761500000000000014, '图谱统计', 1761500000000000010, 4, 'stats', 'rag/graph/stats/GraphStatsView', '', 'N', 'Y', 'C', '0', '0', 'rag:graph:stats', 'chart', '', '', 1761000000000000103, 1761100000000000001, now(), null, null, '图谱统计看板菜单');

-- 将知识图谱菜单关联到超级管理员角色（role_id = 1761300000000000001）
insert into sys_role_menu values (1761300000000000001, 1761500000000000010);
insert into sys_role_menu values (1761300000000000001, 1761500000000000011);
insert into sys_role_menu values (1761300000000000001, 1761500000000000012);
insert into sys_role_menu values (1761300000000000001, 1761500000000000013);
insert into sys_role_menu values (1761300000000000001, 1761500000000000014);
