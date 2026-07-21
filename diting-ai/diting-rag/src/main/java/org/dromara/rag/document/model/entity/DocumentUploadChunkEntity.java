package org.dromara.rag.document.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.time.LocalDateTime;

/**
 * 文档分片上传块实体，对应 rag_document_upload_chunks 表。
 */
@Data
@TableName("rag_document_upload_chunks")
@EqualsAndHashCode(callSuper = true)
public class DocumentUploadChunkEntity extends BaseEntity {

    /** 主键 ID */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /** 所属上传会话标识 */
    private String uploadId;

    /** 分片序号，从 0 开始递增 */
    private Integer chunkIndex;

    /** 当前分片大小，单位：字节 */
    private Long chunkSize;

    /** 当前分片的 SHA-256 哈希值 */
    private String chunkHash;

    /** 对象存储桶名称 */
    private String storageBucket;

    /** 对象存储键（Object Key） */
    private String storageObjectKey;

    /** 该分片上传完成的时间 */
    private LocalDateTime uploadedAt;

    /** 删除标志（0代表存在 1代表删除） */
    @TableLogic
    private String delFlag;
}
