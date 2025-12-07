package com.example.permission.config;

import com.example.permission.websocket.PermissionWebSocketHandler;
import com.example.permission.websocket.UserHandshakeInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * WebSocket配置类
 */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final PermissionWebSocketHandler permissionWebSocketHandler;
    private final UserHandshakeInterceptor userHandshakeInterceptor;

    @Value("${permission.websocket-path:/ws/permission}")
    private String websocketPath;

    public WebSocketConfig(PermissionWebSocketHandler permissionWebSocketHandler,
            UserHandshakeInterceptor userHandshakeInterceptor) {
        this.permissionWebSocketHandler = permissionWebSocketHandler;
        this.userHandshakeInterceptor = userHandshakeInterceptor;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(permissionWebSocketHandler, websocketPath)
                .addInterceptors(userHandshakeInterceptor)
                .setAllowedOrigins("*"); // 生产环境请配置具体域名
    }
}
