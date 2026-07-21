package org.dromara.rag.group.controller;

import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.rag.group.model.dto.CreateGroupRequest;
import org.dromara.rag.group.model.dto.CreateInvitationRequest;
import org.dromara.rag.group.model.vo.GroupMemberResponse;
import org.dromara.rag.group.model.vo.MySentInvitationResponse;
import org.dromara.rag.group.service.GroupManagementService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 群组管理控制器，提供群组创建、成员管理、邀请管理等接口。
 */
@RestController
@RequestMapping("/rag/groups")
public class GroupManagementController {

    private final GroupManagementService groupManagementService;

    public GroupManagementController(GroupManagementService groupManagementService) {
        this.groupManagementService = groupManagementService;
    }

    /** 创建新群组 */
    @PostMapping
    public R<Long> createGroup(@Valid @RequestBody CreateGroupRequest createGroupRequest) {
        return R.ok(groupManagementService.createGroup(createGroupRequest));
    }

    /** 创建群组邀请 */
    @PostMapping("/{groupId}/invitations")
    public R<Long> createInvitation(
            @PathVariable Long groupId,
            @Valid @RequestBody CreateInvitationRequest createInvitationRequest
    ) {
        return R.ok(groupManagementService.createInvitation(groupId, createInvitationRequest));
    }

    /** 查询当前用户发出的所有邀请 */
    @GetMapping("/invitations/my-sent")
    public R<List<MySentInvitationResponse>> listMySentInvitations() {
        return R.ok(groupManagementService.listMySentInvitations());
    }

    /** 查询群组成员列表 */
    @GetMapping("/{groupId}/members")
    public R<List<GroupMemberResponse>> listMembers(@PathVariable Long groupId) {
        return R.ok(groupManagementService.listMembers(groupId));
    }

    /** 移除群组成员 */
    @DeleteMapping("/{groupId}/members/{userId}")
    public R<Void> removeMember(
            @PathVariable Long groupId,
            @PathVariable Long userId
    ) {
        groupManagementService.removeMember(groupId, userId);
        return R.ok(null);
    }

    /** 退出群组 */
    @PostMapping("/{groupId}/leave")
    public R<Void> leaveGroup(@PathVariable Long groupId) {
        groupManagementService.leaveGroup(groupId);
        return R.ok(null);
    }
}
