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
 * 文档上传会话实体，对应 rag_document_upload_sessions 表。
 */
@Data
@TableName("rag_document_upload_sessions")
@EqualsAndHashCode(callSuper = true)
public class DocumentUploadSessionEntity extends BaseEntity {

    /** 主键 ID */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /** 上传会话唯一标识，UUID 字符串 */
    private String uploadId;

    /** 所属群组 ID */
    private Long groupId;

    /** 上传者用户 ID */
    private Long uploaderUserId;

    /** 原始文件名 */
    private String fileName;

    /** 文件扩展名（不含点号） */
    private String fileExt;

    /** MIME 内容类型 */
    private String contentType;

    /** 文件总大小，单位：字节 */
    private Long fileSize;

    /** 文件 SHA-256 哈希值 */
    private String fileHash;

    /** 每个分片的大小，单位：字节 */
    private Long chunkSize;

    /** 总分片数量 */
    private Integer chunkCount;

    /** 上传会话状态：INIT | UPLOADING | COMPLETING | COMPLETED | EXPIRED */
    private String status;

    /** 对象存储桶名称 */
    private String storageBucket;

    /** 合并后的对象存储键（Object Key） */
    private String mergedObjectKey;

    /** 会话过期时间 */
    private LocalDateTime expiresAt;

    /** 删除标志（0代表存在 1代表删除） */
    @TableLogic
    private String delFlag;
}
