package org.dromara.rag.neo4j.extraction;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 三元组抽取任务 Mapper。
 */
@Mapper
public interface TripleExtractionTaskMapper extends BaseMapper<TripleExtractionTaskEntity> {

    /**
     * 批量插入抽取任务记录。
     *
     * @param tasks 任务列表
     */
    int insertBatch(@Param("tasks") List<TripleExtractionTaskEntity> tasks);

    /**
     * 按文档 ID 删除所有抽取任务记录（物理删除，用于重新抽取）。
     *
     * @param documentId 文档 ID
     */
    int deleteByDocumentId(@Param("documentId") Long documentId);

    /**
     * 按文档 ID 查询所有抽取任务记录。
     *
     * @param documentId 文档 ID
     * @return 任务列表
     */
    List<TripleExtractionTaskEntity> selectByDocumentId(@Param("documentId") Long documentId);

    /**
     * 统计文档的抽取进度。
     *
     * @param documentId 文档 ID
     * @return 包含 totalChunks、successCount、failedCount、extractingCount、pendingCount 的 Map
     */
    Map<String, Object> selectProgressByDocumentId(@Param("documentId") Long documentId);

    /**
     * 查询文档下所有抽取成功的任务（含 triple_json），用于后续图谱写入。
     *
     * @param documentId 文档 ID
     * @return 成功的任务列表
     */
    List<TripleExtractionTaskEntity> selectSuccessByDocumentId(@Param("documentId") Long documentId);

    /**
     * 批量统计多个文档的抽取进度（用于列表页）。
     *
     * @param documentIds 文档 ID 列表
     * @return 每个文档的进度统计
     */
    List<Map<String, Object>> selectProgressByDocumentIds(@Param("documentIds") List<Long> documentIds);

    /**
     * 查询所有 READY 文档中三元抽取未完成的 documentId 列表。
     * <p>
     * 通过 LEFT JOIN 找出 rag_documents 中 status='READY' 但在 rag_triple_extraction_tasks
     * 中没有任何记录、或有 PENDING/EXTRACTING/FAILED 状态记录的文档。
     * </p>
     *
     * @return 需要重试三元抽取的文档 ID 列表
     */
    List<Long> selectDocumentsNeedingTripleExtraction();
}
