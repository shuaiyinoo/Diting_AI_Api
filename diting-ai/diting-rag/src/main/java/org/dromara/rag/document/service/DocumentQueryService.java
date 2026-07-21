package org.dromara.rag.document.service;

import org.dromara.system.api.model.LoginUser;

import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rag.enums.DocumentStatus;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.rag.document.mapper.DocumentMapper;
import org.dromara.rag.document.model.dto.DocumentQuery;
import org.dromara.rag.document.model.vo.DocumentListItemVO;
import org.dromara.rag.group.service.GroupMembershipService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 文档查询服务。
 */
@Service
public class DocumentQueryService {

    private final DocumentMapper documentMapper;
    private final GroupMembershipService groupMembershipService;

    public DocumentQueryService(DocumentMapper documentMapper,
                                GroupMembershipService groupMembershipService) {
        this.documentMapper = documentMapper;
        this.groupMembershipService = groupMembershipService;
    }

    /** 查询文档列表，按查询条件筛选当前用户有权查看的文档 */
    public List<DocumentListItemVO> listDocuments(DocumentQuery query) {
        DocumentQuery validatedQuery = normalizeQuery(query);
        return documentMapper.selectReadableDocuments(validatedQuery);
    }

    private DocumentQuery normalizeQuery(DocumentQuery query) {
        DocumentQuery safeQuery = query == null ? new DocumentQuery() : query;
        LoginUser currentUser = LoginHelper.getLoginUser();
        safeQuery.setCurrentUserId(LoginHelper.getUserId());
        if (safeQuery.getGroupId() != null) {
            requireGroupId(safeQuery.getGroupId());
            groupMembershipService.requireGroupReadable(safeQuery.getGroupId());
        }
        if (safeQuery.getUploaderUserId() != null && safeQuery.getUploaderUserId() <= 0) {
            throw new ServiceException("uploaderUserId 非法");
        }
        if (safeQuery.getUploadedFrom() != null
                && safeQuery.getUploadedTo() != null
                && safeQuery.getUploadedFrom().isAfter(safeQuery.getUploadedTo())) {
            throw new ServiceException("uploadedFrom 不能晚于 uploadedTo");
        }
        if (StringUtils.hasText(safeQuery.getGroupRelation())) {
            safeQuery.setGroupRelation(normalizeGroupRelation(safeQuery.getGroupRelation()));
        }
        if (StringUtils.hasText(safeQuery.getStatus())) {
            safeQuery.setStatus(normalizeStatus(safeQuery.getStatus()));
        }
        if (StringUtils.hasText(safeQuery.getFileName())) {
            safeQuery.setFileName(safeQuery.getFileName().trim());
        }
        return safeQuery;
    }

    private String normalizeGroupRelation(String groupRelation) {
        String normalized = groupRelation.trim().toUpperCase();
        return switch (normalized) {
            case "OWNER", "OWNED" -> "OWNED";
            case "MEMBER", "JOINED" -> "JOINED";
            default -> throw new ServiceException("groupRelation 非法");
        };
    }

    private String normalizeStatus(String status) {
        try {
            return DocumentStatus.valueOf(status.trim().toUpperCase()).name();
        } catch (IllegalArgumentException exception) {
            throw new ServiceException("status 非法");
        }
    }

    private void requireGroupId(Long groupId) {
        if (groupId == null || groupId <= 0) {
            throw new ServiceException("groupId 非法");
        }
    }
}
