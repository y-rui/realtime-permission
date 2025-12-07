/**
 * 前端 WebSocket 集成示例
 * 
 * 此代码展示如何在您的前端应用中集成权限实时更新功能
 */

class PermissionWebSocketClient {
    constructor(options = {}) {
        this.wsUrl = options.wsUrl || 'ws://localhost:8080/ws/permission';
        this.userId = options.userId;
        this.onPermissionChange = options.onPermissionChange || (() => { });
        this.onConnect = options.onConnect || (() => { });
        this.onDisconnect = options.onDisconnect || (() => { });
        this.onError = options.onError || (() => { });

        this.ws = null;
        this.reconnectAttempts = 0;
        this.maxReconnectAttempts = 5;
        this.reconnectDelay = 3000;
        this.heartbeatInterval = null;

        // 当前权限（本地缓存）
        this.permissions = new Set();
        this.permissionVersion = 0;
    }

    /**
     * 建立 WebSocket 连接
     */
    connect() {
        if (!this.userId) {
            console.error('userId is required');
            return;
        }

        const url = `${this.wsUrl}?userId=${encodeURIComponent(this.userId)}`;

        try {
            this.ws = new WebSocket(url);

            this.ws.onopen = () => {
                console.log('Permission WebSocket connected');
                this.reconnectAttempts = 0;
                this.startHeartbeat();
                this.onConnect();
            };

            this.ws.onmessage = (event) => {
                this.handleMessage(event.data);
            };

            this.ws.onclose = (event) => {
                console.log('Permission WebSocket disconnected:', event.reason);
                this.stopHeartbeat();
                this.onDisconnect(event);
                this.tryReconnect();
            };

            this.ws.onerror = (error) => {
                console.error('Permission WebSocket error:', error);
                this.onError(error);
            };

        } catch (e) {
            console.error('Failed to connect:', e);
            this.onError(e);
        }
    }

    /**
     * 处理收到的消息
     */
    handleMessage(data) {
        if (data === 'pong') {
            return; // 心跳响应
        }

        try {
            const message = JSON.parse(data);

            // 版本号检查（防止旧消息覆盖新消息）
            if (message.version && message.version <= this.permissionVersion) {
                console.log('Ignoring outdated permission update');
                return;
            }

            // 更新本地权限
            if (message.permissions) {
                this.permissions = new Set(message.permissions);
                this.permissionVersion = message.version || 0;

                // 触发回调
                this.onPermissionChange({
                    type: message.changeType,
                    permissions: Array.from(this.permissions),
                    version: this.permissionVersion,
                    message: message.message,
                    timestamp: message.timestamp
                });
            }

        } catch (e) {
            console.error('Failed to parse message:', e);
        }
    }

    /**
     * 断开连接
     */
    disconnect() {
        this.stopHeartbeat();
        if (this.ws) {
            this.ws.close();
            this.ws = null;
        }
    }

    /**
     * 检查用户是否有指定权限
     */
    hasPermission(permission) {
        return this.permissions.has(permission);
    }

    /**
     * 检查用户是否有任意一个指定权限
     */
    hasAnyPermission(permissions) {
        return permissions.some(p => this.permissions.has(p));
    }

    /**
     * 检查用户是否有所有指定权限
     */
    hasAllPermissions(permissions) {
        return permissions.every(p => this.permissions.has(p));
    }

    /**
     * 获取当前所有权限
     */
    getPermissions() {
        return Array.from(this.permissions);
    }

    /**
     * 启动心跳
     */
    startHeartbeat() {
        this.heartbeatInterval = setInterval(() => {
            if (this.ws && this.ws.readyState === WebSocket.OPEN) {
                this.ws.send('ping');
            }
        }, 30000);
    }

    /**
     * 停止心跳
     */
    stopHeartbeat() {
        if (this.heartbeatInterval) {
            clearInterval(this.heartbeatInterval);
            this.heartbeatInterval = null;
        }
    }

    /**
     * 尝试重连
     */
    tryReconnect() {
        if (this.reconnectAttempts >= this.maxReconnectAttempts) {
            console.log('Max reconnect attempts reached');
            return;
        }

        this.reconnectAttempts++;
        console.log(`Reconnecting (${this.reconnectAttempts}/${this.maxReconnectAttempts})...`);

        setTimeout(() => {
            this.connect();
        }, this.reconnectDelay);
    }
}

// ======================================================
// 使用示例
// ======================================================

/*
// 1. 创建客户端实例
const permissionClient = new PermissionWebSocketClient({
    wsUrl: 'ws://your-server.com/ws/permission',
    userId: 'user123',  // 当前登录用户ID
    
    // 权限变更回调
    onPermissionChange: (data) => {
        console.log('权限已更新:', data);
        
        // 更新UI
        updateMenusBasedOnPermissions(data.permissions);
        
        // 显示通知
        showNotification('权限已更新', data.message);
    },
    
    onConnect: () => {
        console.log('已连接到权限服务');
    },
    
    onDisconnect: () => {
        console.log('与权限服务断开连接');
    }
});

// 2. 用户登录后建立连接
function onUserLogin(userId) {
    permissionClient.userId = userId;
    permissionClient.connect();
}

// 3. 检查权限
function canUserEdit() {
    return permissionClient.hasPermission('EDIT');
}

function canUserDelete() {
    return permissionClient.hasPermission('DELETE');
}

// 4. 用户登出时断开连接
function onUserLogout() {
    permissionClient.disconnect();
}
*/

// 导出（用于模块化环境）
if (typeof module !== 'undefined' && module.exports) {
    module.exports = PermissionWebSocketClient;
}
