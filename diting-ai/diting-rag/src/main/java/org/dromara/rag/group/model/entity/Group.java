package org.dromara.rag.group.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import org.dromara.rag.enums.GroupStatus;

/**
 * 群组实体，映射 rag_groups 表。
 */
@TableName("rag_groups")
@Data
@EqualsAndHashCode(callSuper = true)
public class Group extends BaseEntity {

    /** 主键 */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /** 群组编码，对外展示用，不可修改 */
    private String groupCode;

    /** 群组名称 */
    private String groupName;

    /** 群组描述 */
    private String description;

    /** 创建者用户 ID */
    private Long ownerUserId;

    /** 群组状态 */
    private GroupStatus status;

    /** 删除标志（0代表存在 1代表删除） */
    @TableLogic
    private String delFlag;
}
