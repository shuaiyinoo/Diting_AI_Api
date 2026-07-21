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
 * 文档元数据实体，对应 rag_documents 表。
 */
@Data
@TableName("rag_documents")
@EqualsAndHashCode(callSuper = true)
public class DocumentEntity extends BaseEntity {

    /** 主键 ID */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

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

    /** 文件大小，单位：字节 */
    private Long fileSize;

    /** 文件 SHA-256 哈希值 */
    private String fileHash;

    /** 对象存储桶名称 */
    private String storageBucket;

    /** 对象存储键（Object Key） */
    private String storageObjectKey;

    /** 文档处理状态：UPLOADED | PROCESSING | READY | FAILED */
    private String status;

    /** 删除标志（0代表存在 1代表删除） */
    @TableLogic
    private String delFlag;

    /** 处理失败时的错误原因描述 */
    private String failureReason;

    /** 文档预览文本 */
    private String previewText;

    /** 上传时间 */
    private LocalDateTime uploadedAt;

    /** 处理完成时间 */
    private LocalDateTime processedAt;
}
