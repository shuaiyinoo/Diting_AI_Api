package org.dromara.rag.group.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import org.dromara.rag.enums.GroupJoinRequestStatus;

import java.time.LocalDateTime;

/**
 * 群组加入申请实体，映射 rag_group_join_requests 表。
 */
@TableName("rag_group_join_requests")
@Data
@EqualsAndHashCode(callSuper = true)
public class GroupJoinRequest extends BaseEntity {

    /** 主键 */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /** 群组 ID */
    private Long groupId;

    /** 申请人用户 ID */
    private Long applicantUserId;

    /** 审批人用户 ID */
    private Long decidedByUserId;

    /** 申请状态 */
    private GroupJoinRequestStatus status;

    /** 审批时间 */
    private LocalDateTime decidedAt;

    /** 删除标志（0代表存在 1代表删除） */
    @TableLogic
    private String delFlag;
}
