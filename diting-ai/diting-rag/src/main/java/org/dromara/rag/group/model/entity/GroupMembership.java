package org.dromara.rag.group.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import org.dromara.rag.enums.GroupRole;

/**
 * 群组成员关系实体，映射 rag_group_memberships 表。
 */
@TableName("rag_group_memberships")
@Data
@EqualsAndHashCode(callSuper = true)
public class GroupMembership extends BaseEntity {

    /** 主键 */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /** 群组 ID */
    private Long groupId;

    /** 用户 ID */
    private Long userId;

    /** 群组角色 */
    private GroupRole role;

    /** 删除标志（0代表存在 1代表删除） */
    @TableLogic
    private String delFlag;
}
