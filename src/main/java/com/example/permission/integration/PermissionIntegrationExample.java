package com.example.permission.integration;

import com.example.permission.service.RealtimePermissionService;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * 权限实时更新集成示例
 * 
 * 此类展示如何将实时权限更新模块集成到您现有的权限系统中。
 * 
 * ======================================================
 * 集成步骤：
 * ======================================================
 * 
 * 1. 添加依赖：
 * 将本模块的核心类复制到您的项目中，或将本模块作为子模块引入
 * 
 * 2. 配置 Redis：
 * 确保您的 application.yml 中配置了 Redis 连接信息
 * 
 * 3. 配置 WebSocket：
 * 确保 WebSocket 端口可访问，配置好 CORS
 * 
 * 4. 在您的权限修改服务中注入 RealtimePermissionService：
 * 
 * @Autowired
 *            private RealtimePermissionService realtimePermissionService;
 * 
 *            5. 在权限修改逻辑完成后，调用通知方法：
 *            realtimePermissionService.notifyPermissionChange(userId,
 *            newPermissions, ...);
 * 
 *            6. 前端集成：
 *            用户登录后建立 WebSocket 连接，监听权限变更消息
 * 
 *            ======================================================
 */
@Component
public class PermissionIntegrationExample {

    private final RealtimePermissionService realtimePermissionService;

    public PermissionIntegrationExample(RealtimePermissionService realtimePermissionService) {
        this.realtimePermissionService = realtimePermissionService;
    }

    /**
     * 示例：在您现有的权限修改方法中集成实时更新
     * 
     * 假设这是您现有的权限修改服务方法
     */
    public void updateUserPermissionsInYourSystem(String userId,
            Set<String> newPermissions,
            String operatorId,
            String clientIp) {

        // ========================================
        // 第1步：您现有的权限修改逻辑
        // ========================================
        // 例如：更新数据库中的用户权限
        // userPermissionDao.updatePermissions(userId, newPermissions);
        // 或者：
        // userRoleService.updateUserRoles(userId, roles);

        // ========================================
        // 第2步：调用实时更新模块（只需添加这一行）
        // ========================================
        realtimePermissionService.notifyPermissionChange(
                userId, // 被修改权限的用户ID
                newPermissions, // 修改后的完整权限列表
                operatorId, // 操作人ID（管理员）
                clientIp, // 客户端IP（可选，用于审计）
                "管理员修改了用户权限" // 变更描述（可选）
        );

        // 完成！用户会立即收到 WebSocket 推送
    }

    /**
     * 示例：新增权限
     */
    public void addPermissionsToUser(String userId,
            Set<String> permissionsToAdd,
            String operatorId,
            String clientIp) {

        // 您现有的新增权限逻辑...
        // userPermissionDao.addPermissions(userId, permissionsToAdd);

        // 通知用户权限变更
        realtimePermissionService.addPermissions(userId, permissionsToAdd,
                operatorId, clientIp);
    }

    /**
     * 示例：移除权限
     */
    public void removePermissionsFromUser(String userId,
            Set<String> permissionsToRemove,
            String operatorId,
            String clientIp) {

        // 您现有的移除权限逻辑...
        // userPermissionDao.removePermissions(userId, permissionsToRemove);

        // 通知用户权限变更
        realtimePermissionService.removePermissions(userId, permissionsToRemove,
                operatorId, clientIp);
    }

    /**
     * 示例：用户登录时加载权限并缓存
     * 
     * 在用户登录成功后调用，将权限缓存到 Redis
     */
    public Set<String> loadUserPermissionsOnLogin(String userId) {

        // 1. 从您的数据库加载用户权限
        // Set<String> permissions = userPermissionDao.getPermissions(userId);
        Set<String> permissions = Set.of("READ", "WRITE"); // 示例

        // 2. 缓存到 Redis（可选，用于后续快速读取）
        realtimePermissionService.refreshPermissionCache(userId, permissions);

        return permissions;
    }
}
