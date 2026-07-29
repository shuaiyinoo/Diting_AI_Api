package org.dromara.rag.ingestion.service;

import org.dromara.rag.ingestion.model.entity.DocumentChunkEntity;

import java.util.List;

/**
 * 文档摄取处理器，定义将文档内容切分并写入向量库的核心契约。
 *
 * @author Argus-RAG Team
 * @since 1.0.0
 */
public interface DocumentIngestionProcessor {

    /**
     * 对指定文档执行完整的摄取流程（切分 + 向量写入）。
     *
     * @param documentId 待摄取文档的 ID
     * @param groupId    文档所属群组的 ID，用于向量库元数据标注
     */
    void process(Long documentId, Long groupId);

    /**
     * 异步执行知识图谱摄入（三元组抽取 + Neo4j 写入）。
     * <p>
     * 该方法由 {@code DocumentIngestionAsyncService} 在文档已置为 {@code READY} 之后触发，
     * 在后台线程运行，不阻塞文档状态流转；任何异常仅记录警告日志，不影响主流程。
     * 调用方需传入已加载的切片列表以避免依赖尚未提交的事务。
     * </p>
     *
     * @param documentId 文档 ID
     * @param groupId    群组 ID
     * @param chunks     已持久化的切片列表（由调用方在同一事务内加载后传入）
     * @param fileName   原始文件名
     */
    void ingestKnowledgeGraph(Long documentId, Long groupId,
                              List<DocumentChunkEntity> chunks, String fileName);
}
