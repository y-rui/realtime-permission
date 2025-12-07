package com.example.permission.controller;

import com.example.permission.service.RealtimePermissionService;
import com.example.permission.websocket.PermissionWebSocketHandler;
import jakarta.servlet.http.HttpServletRequest;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * 权限管理API控制器
 * 
 * 提供权限变更的REST接口，供管理后台调用。
 * 
 * 注意：在实际项目中，请添加必要的权限校验（如@PreAuthorize）
 * 确保只有管理员才能调用这些接口。
 */
@Slf4j
@RestController
@RequestMapping("/api/permission")
public class PermissionController {

    private final RealtimePermissionService permissionService;
    private final PermissionWebSocketHandler webSocketHandler;

    public PermissionController(RealtimePermissionService permissionService,
            PermissionWebSocketHandler webSocketHandler) {
        this.permissionService = permissionService;
        this.webSocketHandler = webSocketHandler;
    }

    /**
     * 更新用户权限（全量更新）
     * 
     * 管理员调用此接口修改用户权限后，会自动：
     * 1. 更新Redis缓存
     * 2. 通过WebSocket实时推送给用户
     * 3. 记录审计日志
     */
    @PutMapping("/{userId}")
    public ResponseEntity<Map<String, Object>> updateUserPermissions(
            @PathVariable String userId,
            @RequestBody PermissionUpdateRequest request,
            HttpServletRequest httpRequest) {

        // 获取操作人ID（实际项目中应从Token/Session获取）
        String operatorId = request.getOperatorId() != null ? request.getOperatorId() : "admin";
        String clientIp = getClientIp(httpRequest);

        log.info("收到权限更新请求: userId={}, operatorId={}, permissions={}",
                userId, operatorId, request.getPermissions());

        // 调用核心服务更新权限
        permissionService.notifyPermissionChange(
                userId,
                request.getPermissions(),
                operatorId,
                clientIp,
                request.getDescription());

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "权限已更新并推送给用户");
        response.put("userId", userId);
        response.put("permissions", request.getPermissions());
        response.put("version", permissionService.getPermissionVersion(userId));

        return ResponseEntity.ok(response);
    }

    /**
     * 新增权限
     */
    @PostMapping("/{userId}/add")
    public ResponseEntity<Map<String, Object>> addPermissions(
            @PathVariable String userId,
            @RequestBody PermissionUpdateRequest request,
            HttpServletRequest httpRequest) {

        String operatorId = request.getOperatorId() != null ? request.getOperatorId() : "admin";
        String clientIp = getClientIp(httpRequest);

        permissionService.addPermissions(userId, request.getPermissions(),
                operatorId, clientIp);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "已新增权限");

        return ResponseEntity.ok(response);
    }

    /**
     * 移除权限
     */
    @PostMapping("/{userId}/remove")
    public ResponseEntity<Map<String, Object>> removePermissions(
            @PathVariable String userId,
            @RequestBody PermissionUpdateRequest request,
            HttpServletRequest httpRequest) {

        String operatorId = request.getOperatorId() != null ? request.getOperatorId() : "admin";
        String clientIp = getClientIp(httpRequest);

        permissionService.removePermissions(userId, request.getPermissions(),
                operatorId, clientIp);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "已移除权限");

        return ResponseEntity.ok(response);
    }

    /**
     * 获取用户当前权限
     */
    @GetMapping("/{userId}")
    public ResponseEntity<Map<String, Object>> getUserPermissions(
            @PathVariable String userId) {

        Set<String> permissions = permissionService.getUserPermissions(userId);

        Map<String, Object> response = new HashMap<>();
        response.put("userId", userId);
        response.put("permissions", permissions);
        response.put("version", permissionService.getPermissionVersion(userId));
        response.put("isOnline", webSocketHandler.isUserOnline(userId));

        return ResponseEntity.ok(response);
    }

    /**
     * 获取系统状态
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getStatus() {
        Map<String, Object> response = new HashMap<>();
        response.put("onlineUsers", webSocketHandler.getOnlineUserCount());
        response.put("timestamp", System.currentTimeMillis());

        return ResponseEntity.ok(response);
    }

    /**
     * 清除用户权限缓存
     */
    @DeleteMapping("/{userId}/cache")
    public ResponseEntity<Map<String, Object>> invalidateCache(
            @PathVariable String userId) {

        permissionService.invalidateCache(userId);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "缓存已清除");

        return ResponseEntity.ok(response);
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        // 多个代理情况下取第一个
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }

    /**
     * 权限更新请求DTO
     */
    @Data
    public static class PermissionUpdateRequest {
        private Set<String> permissions;
        private String operatorId;
        private String description;
    }
}
