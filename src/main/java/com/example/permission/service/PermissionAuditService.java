package com.example.permission.service;

import com.example.permission.entity.PermissionAuditLog;
import com.example.permission.mapper.PermissionAuditLogMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.Set;

/**
 * 权限审计日志服务
 * 
 * 记录所有权限变更操作，用于审计和追溯。
 */
@Slf4j
@Service
public class PermissionAuditService {

    private final PermissionAuditLogMapper auditLogMapper;

    public PermissionAuditService(PermissionAuditLogMapper auditLogMapper) {
        this.auditLogMapper = auditLogMapper;
    }

    /**
     * 异步记录权限变更日志
     * 
     * @param userId            被修改权限的用户ID
     * @param operatorId        操作人ID
     * @param operationType     操作类型
     * @param permissionsBefore 变更前权限
     * @param permissionsAfter  变更后权限
     * @param description       变更描述
     * @param clientIp          客户端IP
     */
    @Async
    public void logPermissionChange(String userId,
            String operatorId,
            String operationType,
            Set<String> permissionsBefore,
            Set<String> permissionsAfter,
            String description,
            String clientIp) {
        try {
            PermissionAuditLog auditLog = new PermissionAuditLog();
            auditLog.setUserId(userId);
            auditLog.setOperatorId(operatorId);
            auditLog.setOperationType(operationType);
            auditLog.setPermissionsBefore(setToString(permissionsBefore));
            auditLog.setPermissionsAfter(setToString(permissionsAfter));
            auditLog.setDescription(description);
            auditLog.setClientIp(clientIp);

            auditLogMapper.insert(auditLog);

            log.info("已记录权限变更审计日志: 用户={}, 操作人={}, 类型={}",
                    userId, operatorId, operationType);

        } catch (Exception e) {
            log.error("记录权限变更审计日志失败", e);
        }
    }

    private String setToString(Set<String> permissions) {
        if (permissions == null || permissions.isEmpty()) {
            return "[]";
        }
        return permissions.toString();
    }
}
