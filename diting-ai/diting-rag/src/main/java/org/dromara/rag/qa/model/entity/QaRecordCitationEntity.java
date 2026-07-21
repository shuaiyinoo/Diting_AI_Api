package org.dromara.rag.qa.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

/** QA 引用快照实体，对应 rag_qa_record_citations 表。 */
@Data
@TableName("rag_qa_record_citations")
@EqualsAndHashCode(callSuper = true)
public class QaRecordCitationEntity extends BaseEntity {

    /** 引用快照主键 */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /** 所属 QA 问答记录 ID */
    private Long qaRecordId;

    /** 来源文档 ID */
    private Long documentId;

    /** 来源文档版本 ID */
    private Long documentVersionId;

    /** 来源切片 ID */
    private Long chunkId;

    /** 切片在文档中的序号 */
    private Integer chunkIndex;

    /** 合并证据片段的起始切片序号 */
    private Integer startChunkIndex;

    /** 合并证据片段的结束切片序号 */
    private Integer endChunkIndex;

    /** 来源文件名 */
    private String fileName;

    /** 最终相关性得分 */
    private Double score;

    /** 检索来源类型 */
    private String retrievalSource;

    /** 向量检索得分 */
    private Double vectorScore;

    /** 关键词检索得分 */
    private Double keywordScore;

    /** 混合检索融合得分 */
    private Double hybridScore;

    /** 回答时使用的证据文本快照 */
    private String snippet;

    /** 删除标志（0代表存在 1代表删除） */
    @TableLogic
    private String delFlag;
}
