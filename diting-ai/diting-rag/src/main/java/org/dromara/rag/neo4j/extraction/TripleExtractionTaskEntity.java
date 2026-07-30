package org.dromara.rag.neo4j.extraction;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.time.LocalDateTime;

/**
 * 三元组抽取任务实体，映射 rag_triple_extraction_tasks 表。
 * <p>
 * 每个 chunk 对应一条记录，记录 LLM 抽取的三元组 JSON 和状态。
 * 当文档下所有 chunk 均为 SUCCESS 时，触发后续图谱写入操作。
 * </p>
 */
@Data
@TableName("rag_triple_extraction_tasks")
@EqualsAndHashCode(callSuper = true)
public class TripleExtractionTaskEntity extends BaseEntity {

    /** 主键 ID */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /** 所属文档 ID */
    private Long documentId;

    /** 所属群组 ID */
    private Long groupId;

    /** 触发抽取的用户 ID */
    private Long userId;

    /** 关联切片 ID */
    private Long chunkId;

    /** 切片在文档中的序号 */
    private Integer chunkIndex;

    /** LLM 抽取的三元组 JSON 原文 */
    private String tripleJson;

    /** 抽取的三元组数量 */
    private Integer tripleCount;

    /** 抽取的实体数量 */
    private Integer entityCount;

    /** 抽取状态：PENDING | EXTRACTING | SUCCESS | FAILED */
    private String status;

    /** 抽取失败时的错误信息 */
    private String errorMessage;

    /** 抽取完成时间 */
    private LocalDateTime extractedAt;

    /** 删除标志（0代表存在 1代表删除） */
    @TableLogic
    private String delFlag;
}
