package org.dromara.rag.ingestion.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.time.LocalDateTime;

/**
 * 索引任务实体，映射 rag_ingestion_jobs 表。
 */
@Data
@TableName("rag_ingestion_jobs")
@EqualsAndHashCode(callSuper = true)
public class IngestionJobEntity extends BaseEntity {

    /** 任务主键 */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /** 关联的文档 ID */
    private Long documentId;

    /** 关联的知识库 ID */
    private Long groupId;

    /** 任务类型 */
    private String jobType;

    /** 任务状态 */
    private String status;

    /** 当前重试次数 */
    private Integer retryCount;

    /** 最大重试次数 */
    private Integer maxRetries;

    /** 执行该任务的 Worker 标识 */
    private String workerId;

    /** 任务开始时间 */
    private LocalDateTime startedAt;

    /** 任务完成时间 */
    private LocalDateTime finishedAt;

    /** 下次重试时间 */
    private LocalDateTime nextRetryAt;

    /** 最近一次失败的错误信息 */
    private String lastError;

    /** 删除标志（0代表存在 1代表删除） */
    @TableLogic
    private String delFlag;
}
