package com.example.permission.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Set;

/**
 * 实时权限更新服务 - 核心业务逻辑
 * 
 * 此服务提供权限更新的核心功能，可以集成到您现有的权限系统中。
 * 
 * 集成方式：
 * 1. 在您现有的权限修改接口中注入此服务
 * 2. 权限修改后调用 notifyPermissionChange() 方法
 * 3. 客户端通过 WebSocket 接收实时推送
 */
@Slf4j
@Service
public class RealtimePermissionService {

    /**
     * 变更类型常量
     */
    public static final String CHANGE_TYPE_FULL_UPDATE = "FULL_UPDATE"; // 全量更新
    public static final String CHANGE_TYPE_ADD = "ADD"; // 新增权限
    public static final String CHANGE_TYPE_REMOVE = "REMOVE"; // 移除权限

    private final PermissionCacheService cacheService;
    private final PermissionAuditService auditService;

    public RealtimePermissionService(PermissionCacheService cacheService,
            PermissionAuditService auditService) {
        this.cacheService = cacheService;
        this.auditService = auditService;
    }

    /**
     * 【核心方法】通知用户权限变更
     * 
     * 在您现有的权限修改逻辑中，修改完数据库后调用此方法：
     * 1. 更新 Redis 缓存
     * 2. 发布变更消息到 Redis Pub/Sub
     * 3. 所有服务节点收到消息后，向在线用户推送 WebSocket 消息
     * 
     * @param userId         被修改权限的用户ID
     * @param newPermissions 修改后的完整权限列表
     * @param operatorId     操作人ID（管理员）
     * @param clientIp       客户端IP
     * @param description    变更描述（可选）
     */
    public void notifyPermissionChange(String userId,
            Set<String> newPermissions,
            String operatorId,
            String clientIp,
            String description) {

        log.info("开始处理用户 {} 的权限变更, 操作人: {}", userId, operatorId);

        // 1. 获取变更前的权限（用于审计）
        Set<String> oldPermissions = cacheService.getUserPermissions(userId);
        if (oldPermissions == null) {
            oldPermissions = new HashSet<>();
        }

        // 2. 更新 Redis 缓存
        cacheService.setUserPermissions(userId, newPermissions);

        // 3. 发布权限变更消息（通过 Redis Pub/Sub 广播到所有节点）
        String changeDescription = description != null ? description : "权限已更新";
        cacheService.publishPermissionChange(userId, CHANGE_TYPE_FULL_UPDATE,
                newPermissions, changeDescription);

        // 4. 记录审计日志（异步）
        auditService.logPermissionChange(userId, operatorId, CHANGE_TYPE_FULL_UPDATE,
                oldPermissions, newPermissions, changeDescription, clientIp);

        log.info("用户 {} 权限变更处理完成", userId);
    }

    /**
     * 新增权限
     */
    public void addPermissions(String userId,
            Set<String> permissionsToAdd,
            String operatorId,
            String clientIp) {

        Set<String> currentPermissions = cacheService.getUserPermissions(userId);
        if (currentPermissions == null) {
            currentPermissions = new HashSet<>();
        }

        Set<String> oldPermissions = new HashSet<>(currentPermissions);
        currentPermissions.addAll(permissionsToAdd);

        cacheService.setUserPermissions(userId, currentPermissions);
        cacheService.publishPermissionChange(userId, CHANGE_TYPE_ADD,
                currentPermissions, "新增权限: " + permissionsToAdd);

        auditService.logPermissionChange(userId, operatorId, CHANGE_TYPE_ADD,
                oldPermissions, currentPermissions, "新增权限: " + permissionsToAdd, clientIp);
    }

    /**
     * 移除权限
     */
    public void removePermissions(String userId,
            Set<String> permissionsToRemove,
            String operatorId,
            String clientIp) {

        Set<String> currentPermissions = cacheService.getUserPermissions(userId);
        if (currentPermissions == null) {
            return;
        }

        Set<String> oldPermissions = new HashSet<>(currentPermissions);
        currentPermissions.removeAll(permissionsToRemove);

        cacheService.setUserPermissions(userId, currentPermissions);
        cacheService.publishPermissionChange(userId, CHANGE_TYPE_REMOVE,
                currentPermissions, "移除权限: " + permissionsToRemove);

        auditService.logPermissionChange(userId, operatorId, CHANGE_TYPE_REMOVE,
                oldPermissions, currentPermissions, "移除权限: " + permissionsToRemove, clientIp);
    }

    /**
     * 获取用户权限（优先从缓存读取）
     */
    public Set<String> getUserPermissions(String userId) {
        return cacheService.getUserPermissions(userId);
    }

    /**
     * 刷新用户权限缓存
     * 
     * @param userId      用户ID
     * @param permissions 从数据库查询的权限列表
     */
    public void refreshPermissionCache(String userId, Set<String> permissions) {
        cacheService.setUserPermissions(userId, permissions);
    }

    /**
     * 清除用户权限缓存（强制下次从数据库加载）
     */
    public void invalidateCache(String userId) {
        cacheService.deleteUserPermissions(userId);
    }

    /**
     * 获取用户权限版本号
     */
    public Long getPermissionVersion(String userId) {
        return cacheService.getPermissionVersion(userId);
    }
}
