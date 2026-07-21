package org.dromara.rag.assistant.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.time.LocalDateTime;

@TableName("rag_assistant_sessions")
@Data
@EqualsAndHashCode(callSuper = true)
public class AssistantSessionEntity extends BaseEntity {

    /** 会话ID，主键 */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /** 所属用户ID */
    private Long userId;

    /** 会话标题 */
    private String title;

    /** 会话状态：ACTIVE | ARCHIVED | DELETED */
    private String status;

    /** 最后消息时间 */
    private LocalDateTime lastMessageAt;

    /** 删除标志（0代表存在 1代表删除） */
    @TableLogic
    private String delFlag;
}
