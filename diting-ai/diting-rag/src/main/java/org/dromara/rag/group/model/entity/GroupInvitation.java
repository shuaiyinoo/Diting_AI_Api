package org.dromara.rag.group.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import org.dromara.rag.enums.GroupInvitationStatus;

import java.time.LocalDateTime;

/**
 * 群组邀请实体，映射 rag_group_invitations 表。
 */
@TableName("rag_group_invitations")
@Data
@EqualsAndHashCode(callSuper = true)
public class GroupInvitation extends BaseEntity {

    /** 主键 */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /** 群组 ID */
    private Long groupId;

    /** 邀请人用户 ID */
    private Long inviterUserId;

    /** 被邀请人用户 ID */
    private Long inviteeUserId;

    /** 邀请状态 */
    private GroupInvitationStatus status;

    /** 决定时间（接受/拒绝时设置） */
    private LocalDateTime decidedAt;

    /** 删除标志（0代表存在 1代表删除） */
    @TableLogic
    private String delFlag;
}
