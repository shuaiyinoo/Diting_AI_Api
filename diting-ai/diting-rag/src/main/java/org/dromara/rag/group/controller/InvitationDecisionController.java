package org.dromara.rag.group.controller;

import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.rag.group.service.GroupManagementService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 邀请决策控制器，提供接受、拒绝、取消邀请等接口。
 */
@RestController
@RequestMapping("/rag/invitations")
public class InvitationDecisionController {

    private final GroupManagementService groupManagementService;

    public InvitationDecisionController(GroupManagementService groupManagementService) {
        this.groupManagementService = groupManagementService;
    }

    /** 接受群组邀请 */
    @PostMapping("/{invitationId}/accept")
    public R<Void> acceptInvitation(@PathVariable Long invitationId) {
        groupManagementService.acceptInvitation(invitationId);
        return R.ok(null);
    }

    /** 拒绝群组邀请 */
    @PostMapping("/{invitationId}/reject")
    public R<Void> rejectInvitation(@PathVariable Long invitationId) {
        groupManagementService.rejectInvitation(invitationId);
        return R.ok(null);
    }

    /** 取消群组邀请 */
    @PostMapping("/{invitationId}/cancel")
    public R<Void> cancelInvitation(@PathVariable Long invitationId) {
        groupManagementService.cancelInvitation(invitationId);
        return R.ok(null);
    }
}
