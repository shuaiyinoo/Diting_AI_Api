package org.dromara.rag.metrics.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.math.BigDecimal;

/**
 * LLM 用量记录实体类。
 */
@Data
@TableName("rag_llm_usage_records")
@EqualsAndHashCode(callSuper = true)
public class LlmUsageRecordEntity extends BaseEntity {

    /** 记录主键 ID */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /** 调用用户 ID */
    private Long userId;

    /** 知识库组 ID */
    private Long groupId;

    /** 所属模块：QA / ASSISTANT */
    private String module;

    /** 调用端点 */
    private String endpoint;

    /** 会话 ID */
    private String sessionId;

    /** 输入 token 数量 */
    private Integer promptTokens;

    /** 输出 token 数量 */
    private Integer completionTokens;

    /** 总 token 数量 */
    private Integer totalTokens;

    /** 是否为估算值 */
    private Boolean isEstimated;

    /** 成本金额 */
    private BigDecimal costAmount;

    /** 成本货币类型 */
    private String costCurrency;

    /** 调用耗时（毫秒） */
    private Long latencyMs;

    /** 调用是否成功 */
    private Boolean success;

    /** 错误信息 */
    private String errorMessage;

    /** 模型名称 */
    private String modelName;

    /** 删除标志（0代表存在 1代表删除） */
    @TableLogic
    private String delFlag;
}
