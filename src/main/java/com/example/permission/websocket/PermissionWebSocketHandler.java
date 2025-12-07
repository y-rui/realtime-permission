package com.example.permission.websocket;

import com.example.permission.entity.PermissionChangeMessage;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 权限变更WebSocket处理器
 * 
 * 负责管理用户的WebSocket连接，并向指定用户推送权限变更消息。
 * 在集群环境中，每个节点维护自己的连接池，
 * 通过Redis Pub/Sub实现跨节点消息广播。
 */
@Slf4j
@Component
public class PermissionWebSocketHandler extends TextWebSocketHandler {

    /**
     * 用户ID -> WebSocket会话的映射
     * 注意：在集群环境中，每个节点只存储连接到该节点的用户
     */
    private final ConcurrentHashMap<String, WebSocketSession> userSessions = new ConcurrentHashMap<>();

    private final ObjectMapper objectMapper;

    public PermissionWebSocketHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String userId = getUserId(session);
        if (userId != null) {
            // 如果用户已有旧连接，关闭旧连接（防止多端登录冲突）
            WebSocketSession oldSession = userSessions.put(userId, session);
            if (oldSession != null && oldSession.isOpen()) {
                oldSession.close(CloseStatus.NORMAL.withReason("New connection established"));
            }
            log.info("用户 {} WebSocket连接已建立, SessionId: {}", userId, session.getId());
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        String userId = getUserId(session);
        if (userId != null) {
            // 只有当当前session是活跃session时才移除
            userSessions.remove(userId, session);
            log.info("用户 {} WebSocket连接已关闭, 状态: {}", userId, status);
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        // 处理客户端发来的消息（如心跳、权限请求等）
        String payload = message.getPayload();
        log.debug("收到客户端消息: {}", payload);

        // 可以在这里处理客户端的心跳或其他请求
        if ("ping".equals(payload)) {
            session.sendMessage(new TextMessage("pong"));
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        String userId = getUserId(session);
        log.error("用户 {} WebSocket传输错误: {}", userId, exception.getMessage());

        if (session.isOpen()) {
            session.close(CloseStatus.SERVER_ERROR);
        }
    }

    /**
     * 向指定用户推送权限变更消息
     * 
     * @param userId  目标用户ID
     * @param message 权限变更消息
     * @return 是否成功推送（false表示用户不在线或推送失败）
     */
    public boolean sendToUser(String userId, PermissionChangeMessage message) {
        WebSocketSession session = userSessions.get(userId);

        if (session == null || !session.isOpen()) {
            log.debug("用户 {} 不在当前节点或连接已关闭", userId);
            return false;
        }

        try {
            String jsonMessage = objectMapper.writeValueAsString(message);
            session.sendMessage(new TextMessage(jsonMessage));
            log.info("成功向用户 {} 推送权限变更消息", userId);
            return true;
        } catch (IOException e) {
            log.error("向用户 {} 推送消息失败: {}", userId, e.getMessage());
            return false;
        }
    }

    /**
     * 广播消息给所有在线用户（用于全局权限变更等场景）
     */
    public void broadcastToAll(PermissionChangeMessage message) {
        String jsonMessage;
        try {
            jsonMessage = objectMapper.writeValueAsString(message);
        } catch (IOException e) {
            log.error("序列化广播消息失败", e);
            return;
        }

        userSessions.forEach((userId, session) -> {
            if (session.isOpen()) {
                try {
                    session.sendMessage(new TextMessage(jsonMessage));
                } catch (IOException e) {
                    log.error("向用户 {} 广播消息失败", userId, e);
                }
            }
        });
    }

    /**
     * 检查用户是否在线（在当前节点）
     */
    public boolean isUserOnline(String userId) {
        WebSocketSession session = userSessions.get(userId);
        return session != null && session.isOpen();
    }

    /**
     * 获取当前节点在线用户数
     */
    public int getOnlineUserCount() {
        return (int) userSessions.values().stream()
                .filter(WebSocketSession::isOpen)
                .count();
    }

    /**
     * 从WebSocket会话中获取用户ID
     */
    private String getUserId(WebSocketSession session) {
        Object userId = session.getAttributes().get(UserHandshakeInterceptor.USER_ID_KEY);
        return userId != null ? userId.toString() : null;
    }
}
