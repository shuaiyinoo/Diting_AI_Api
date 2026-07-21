-- ===================================================
-- RAG 模块菜单初始化 SQL（PostgreSQL）
-- 依赖：sys_menu 表、sys_role_menu 表
-- 说明：
--   1. 创建 RAG 知识库的一级菜单目录
--   2. 创建知识库管理、文档管理、智能问答、AI 助手、用量统计五个子菜单
--   3. 将所有菜单关联到超级管理员角色
-- ===================================================

-- RAG 知识库目录（一级菜单）
insert into sys_menu values (1761500000000000001, 'RAG知识库', 0, 2, 'rag', null, '', 'N', 'Y', 'M', '0', '0', '', 'documentation', '', '', 1761000000000000103, 1761100000000000001, now(), null, null, 'RAG知识库目录');

-- 知识库管理
insert into sys_menu values (1761500000000000002, '知识库管理', 1761500000000000001, 1, 'groups', 'rag/groups/GroupsPage', '', 'N', 'Y', 'C', '0', '0', 'rag:groups:list', 'tree', '', '', 1761000000000000103, 1761100000000000001, now(), null, null, '知识库管理菜单');

-- 文档管理
insert into sys_menu values (1761500000000000003, '文档管理', 1761500000000000001, 2, 'documents', 'rag/documents/DocumentListView', '', 'N', 'Y', 'C', '0', '0', 'rag:documents:list', 'documentation', '', '', 1761000000000000103, 1761100000000000001, now(), null, null, '文档管理菜单');

-- 智能问答
insert into sys_menu values (1761500000000000004, '智能问答', 1761500000000000001, 3, 'qa', 'rag/qa/QaView', '', 'N', 'Y', 'C', '0', '0', 'rag:qa:ask', 'message', '', '', 1761000000000000103, 1761100000000000001, now(), null, null, '智能问答菜单');

-- AI 助手
insert into sys_menu values (1761500000000000005, 'AI助手', 1761500000000000001, 4, 'assistant', 'rag/assistant/AssistantView', '', 'N', 'Y', 'C', '0', '0', 'rag:assistant:chat', 'chat', '', '', 1761000000000000103, 1761100000000000001, now(), null, null, 'AI助手菜单');

-- 用量统计
insert into sys_menu values (1761500000000000006, '用量统计', 1761500000000000001, 5, 'metrics', 'rag/admin/MetricsView', '', 'N', 'Y', 'C', '0', '0', 'rag:metrics:list', 'chart', '', '', 1761000000000000103, 1761100000000000001, now(), null, null, '用量统计菜单');

-- 将 RAG 菜单关联到超级管理员角色（role_id = 1761300000000000001）
insert into sys_role_menu values (1761300000000000001, 1761500000000000001);
insert into sys_role_menu values (1761300000000000001, 1761500000000000002);
insert into sys_role_menu values (1761300000000000001, 1761500000000000003);
insert into sys_role_menu values (1761300000000000001, 1761500000000000004);
insert into sys_role_menu values (1761300000000000001, 1761500000000000005);
insert into sys_role_menu values (1761300000000000001, 1761500000000000006);
