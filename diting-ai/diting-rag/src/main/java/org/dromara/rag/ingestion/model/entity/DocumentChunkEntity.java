package org.dromara.rag.ingestion.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

/**
 * 文档切片实体，映射 rag_document_chunks 表。
 */
@TableName("rag_document_chunks")
@Data
@EqualsAndHashCode(callSuper = true)
public class DocumentChunkEntity extends BaseEntity {

    /** 切片主键 */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /** 所属文档 ID */
    private Long documentId;

    /** 所属知识库 ID */
    private Long groupId;

    /** 切片在文档中的序号（从 0 开始） */
    private Integer chunkIndex;

    /** 切片文本内容 */
    private String chunkText;

    /** 切片文本摘要 */
    private String chunkSummary;

    /** 切片在原文档中的起始字符位置 */
    private Integer charStart;

    /** 切片在原文档中的结束字符位置 */
    private Integer charEnd;

    /** 切片元数据 JSON */
    private String metadataJson;

    /** 删除标志（0代表存在 1代表删除） */
    @TableLogic
    private String delFlag;
}
