package com.example.permission.websocket;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

/**
 * WebSocket握手拦截器 - 提取用户ID
 * 
 * 用户连接WebSocket时需带上userId参数，例如：
 * ws://localhost:8080/ws/permission?userId=user123
 * 
 * 在实际项目中，建议从JWT Token或Session中获取用户ID
 */
@Component
public class UserHandshakeInterceptor implements HandshakeInterceptor {

    public static final String USER_ID_KEY = "userId";

    @Override
    public boolean beforeHandshake(ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Map<String, Object> attributes) throws Exception {

        if (request instanceof ServletServerHttpRequest servletRequest) {
            HttpServletRequest httpRequest = servletRequest.getServletRequest();

            // 从URL参数获取用户ID（简化示例）
            String userId = httpRequest.getParameter(USER_ID_KEY);

            // 也可以从Header中获取Token并解析用户ID
            // String token = httpRequest.getHeader("Authorization");
            // String userId = parseUserIdFromToken(token);

            if (userId != null && !userId.isEmpty()) {
                attributes.put(USER_ID_KEY, userId);
                return true;
            }
        }

        // 未提供用户ID，拒绝连接
        return false;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Exception exception) {
        // 握手完成后的处理（可选）
    }
}
