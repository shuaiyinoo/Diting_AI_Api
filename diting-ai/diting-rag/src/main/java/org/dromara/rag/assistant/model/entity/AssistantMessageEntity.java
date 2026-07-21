package org.dromara.rag.assistant.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

@TableName("rag_assistant_messages")
@Data
@EqualsAndHashCode(callSuper = true)
public class AssistantMessageEntity extends BaseEntity {

    /** 消息ID，主键 */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /** 所属会话ID */
    private Long sessionId;

    /** 消息角色：USER | ASSISTANT | TOOL */
    private String role;

    /** 消息产生时的工具模式：CHAT | KB_SEARCH */
    private String toolMode;

    /** 知识库组ID，CHAT 模式下为 null */
    private Long groupId;

    /** 消息文本内容 */
    private String content;

    /** 结构化负载数据（JSON格式） */
    private String structuredPayload;

    /** 删除标志（0代表存在 1代表删除） */
    @TableLogic
    private String delFlag;
}
