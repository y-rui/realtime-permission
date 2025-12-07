package com.example.permission.listener;

import com.example.permission.entity.PermissionChangeMessage;
import com.example.permission.websocket.PermissionWebSocketHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

/**
 * Redis消息监听器 - 监听权限变更消息
 * 
 * 在集群环境中，当任意节点发布权限变更消息时，
 * 所有节点都会收到消息并尝试向对应用户推送。
 * 由于用户只连接到一个节点，只有该节点能成功推送。
 */
@Slf4j
@Component
public class PermissionChangeListener implements MessageListener {

    private final PermissionWebSocketHandler webSocketHandler;
    private final ObjectMapper objectMapper;

    public PermissionChangeListener(PermissionWebSocketHandler webSocketHandler,
            ObjectMapper objectMapper) {
        this.webSocketHandler = webSocketHandler;
        this.objectMapper = objectMapper;
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {
        try {
            String messageBody = new String(message.getBody());
            log.debug("收到Redis权限变更消息: {}", messageBody);

            // 解析消息
            PermissionChangeMessage changeMessage = objectMapper.readValue(
                    messageBody, PermissionChangeMessage.class);

            String userId = changeMessage.getUserId();

            // 尝试向本节点的用户推送（如果用户在本节点）
            if (webSocketHandler.isUserOnline(userId)) {
                boolean sent = webSocketHandler.sendToUser(userId, changeMessage);
                if (sent) {
                    log.info("成功推送权限变更给用户 {}: {}", userId, changeMessage.getChangeType());
                }
            }

        } catch (Exception e) {
            log.error("处理权限变更消息失败", e);
        }
    }
}
