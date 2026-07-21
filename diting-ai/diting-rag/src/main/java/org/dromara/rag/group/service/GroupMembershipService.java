package org.dromara.rag.group.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import org.dromara.system.api.model.LoginUser;

import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rag.enums.GroupInvitationStatus;
import org.dromara.rag.enums.GroupRole;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.rag.group.mapper.GroupMembershipMapper;
import org.dromara.rag.group.model.entity.Group;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * 群组成员关系服务，提供群组可见性查询、权限校验等功能。
 */
@Slf4j
@Service
public class GroupMembershipService {

    private static final String NON_MEMBER_MESSAGE = "当前用户不是目标群组成员";
    private static final String NON_OWNER_MESSAGE = "当前用户不是目标群组 OWNER";
    private static final String EXISTING_MEMBER_MESSAGE = "被邀请人已是群组成员";
    private static final String EXISTING_PENDING_INVITATION_MESSAGE = "已存在待处理邀请";
    private final GroupMembershipMapper groupMembershipMapper;

    public GroupMembershipService(
            GroupMembershipMapper groupMembershipMapper
    ) {
        this.groupMembershipMapper = groupMembershipMapper;
    }

    /** 查询当前用户可见的群组列表（拥有的、加入的、待处理的邀请） */
    public GroupQueryResult listVisibleGroups() {
        LoginUser currentUser = LoginHelper.getLoginUser();
        return new GroupQueryResult(
                toVisibleGroups(groupMembershipMapper.selectOwnedGroupsByUserId(LoginHelper.getUserId())),
                toVisibleGroups(groupMembershipMapper.selectJoinedGroupsByUserId(LoginHelper.getUserId())),
                toPendingInvitations(groupMembershipMapper.selectPendingInvitationsByInviteeUserId(LoginHelper.getUserId()))
        );
    }

    /** 要求当前用户为目标群组成员，否则抛出异常，返回当前用户 */
    public LoginUser requireCurrentUserMember(Long groupId) {
        return requireGroupReadable(groupId);
    }

    /** 要求当前用户可读目标群组（即为其成员），否则抛出异常，返回当前用户 */
    public LoginUser requireGroupReadable(Long groupId) {
        LoginUser currentUser = LoginHelper.getLoginUser();
        requireGroupReadable(LoginHelper.getUserId(), groupId);
        return currentUser;
    }

    /** 要求指定用户可读目标群组（即为其成员），否则抛出异常（用于异步线程等无 SaTokenContext 场景） */
    public void requireGroupReadable(Long userId, Long groupId) {
        String role = groupMembershipMapper.selectActiveMembershipRole(userId, requireGroupId(groupId));
        if (role == null) {
            throw new ServiceException(NON_MEMBER_MESSAGE);
        }
    }

    /** 要求当前用户为目标群组 OWNER，否则抛出异常，返回当前用户 */
    public LoginUser requireGroupOwner(Long groupId) {
        LoginUser currentUser = LoginHelper.getLoginUser();
        String role = groupMembershipMapper.selectActiveMembershipRole(LoginHelper.getUserId(), requireGroupId(groupId));
        if (role == null) {
            throw new ServiceException(NON_MEMBER_MESSAGE);
        }
        if (!GroupRole.OWNER.name().equals(role)) {
            throw new ServiceException(NON_OWNER_MESSAGE);
        }
        return currentUser;
    }

    /** 创建待处理的邀请（由其他服务内部调用，调用方需确保已通过权限校验） */
    @Transactional
    public void createPendingInvitation(Long groupId, Long inviteeUserId) {
        Long requiredGroupId = requireGroupId(groupId);
        Long requiredInviteeUserId = requireUserId(inviteeUserId);
        LoginUser currentUser = requireGroupOwner(requiredGroupId);
        rejectDuplicateInvitationTarget(requiredGroupId, requiredInviteeUserId);
        groupMembershipMapper.insertPendingInvitation(
                IdWorker.getId(),
                requiredGroupId,
                LoginHelper.getUserId(),
                requiredInviteeUserId,
                GroupInvitationStatus.PENDING.name()
        );
        log.info("创建待处理邀请: groupId={}, inviterUserId={}, inviteeUserId={}", requiredGroupId, LoginHelper.getUserId(), requiredInviteeUserId);
    }

    private void rejectDuplicateInvitationTarget(Long groupId, Long inviteeUserId) {
        if (hasRows(groupMembershipMapper.countMembershipByGroupIdAndUserId(groupId, inviteeUserId))) {
            throw new ServiceException(EXISTING_MEMBER_MESSAGE);
        }
        if (hasRows(groupMembershipMapper.countPendingInvitation(groupId, inviteeUserId))) {
            throw new ServiceException(EXISTING_PENDING_INVITATION_MESSAGE);
        }
    }

    private Long requireGroupId(Long groupId) {
        if (groupId == null || groupId <= 0) {
            throw new ServiceException("groupId 非法");
        }
        return groupId;
    }

    private Long requireUserId(Long userId) {
        if (userId == null || userId <= 0) {
            throw new ServiceException("被邀请用户非法");
        }
        return userId;
    }

    private boolean hasRows(Long count) {
        return count != null && count > 0;
    }

    private List<VisibleGroup> toVisibleGroups(List<Map<String, Object>> rows) {
        return rows.stream().map(this::toVisibleGroup).toList();
    }

    private List<PendingInvitationItem> toPendingInvitations(List<Map<String, Object>> rows) {
        return rows.stream().map(this::toPendingInvitationItem).toList();
    }


    private VisibleGroup toVisibleGroup(Map<String, Object> row) {
        Number groupId = (Number) row.get("groupId");
        Number pendingRequestCount = (Number) row.get("pendingRequestCount");
        return new VisibleGroup(
                groupId.longValue(), 
                String.valueOf(row.get("groupCode")), 
                String.valueOf(row.get("groupName")),
                row.get("description") == null ? "" : String.valueOf(row.get("description")),
                pendingRequestCount == null ? 0L : pendingRequestCount.longValue(),
                String.valueOf(row.get("createTime"))
        );
    }

    private PendingInvitationItem toPendingInvitationItem(Map<String, Object> row) {
        Number invitationId = (Number) row.get("invitationId");
        Number groupId = (Number) row.get("groupId");
        Number inviterUserId = (Number) row.get("inviterUserId");

        return new PendingInvitationItem(
                invitationId.longValue(),
                groupId.longValue(),
                String.valueOf(row.get("groupCode")),
                String.valueOf(row.get("groupName")),
                row.get("description") == null ? "" : String.valueOf(row.get("description")),
                String.valueOf(row.get("createTime")),
                inviterUserId.longValue(),
                String.valueOf(row.get("inviterDisplayName")),
                String.valueOf(row.get("status"))
        );
    }

    private Long toLong(Object value) {
        return ((Number) value).longValue();
    }

    /** 群组查询结果，包含拥有的群组、加入的群组和待处理邀请 */
    public record GroupQueryResult(
            /** 拥有的群组列表 */
            List<VisibleGroup> ownedGroups,
            /** 加入的群组列表（不含已拥有的） */
            List<VisibleGroup> joinedGroups,
            /** 待处理的邀请列表 */
            List<PendingInvitationItem> pendingInvitations
    ) {
    }

    public record VisibleGroup(
            /** 群组 ID */
            Long groupId,
            /** 群组编码 */
            String groupCode,
            /** 群组名称 */
            String groupName,
            /** 群组描述 */
            String description,
            /** 待处理的申请数量 */
            Long pendingRequestCount,
            /** 创建时间 */
            String createTime
    ) {
    }

    /** 待处理邀请信息 */
    public record PendingInvitationItem(
            Long invitationId,
            Long groupId,
            String groupCode,
            String groupName,
            String description,
            String createTime,
            Long inviterUserId,
            String inviterDisplayName,
            String status
    ) {
    }
}
