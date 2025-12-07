package com.example.permission.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Set;

/**
 * 权限变更消息 - 用于Redis Pub/Sub传输
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PermissionChangeMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 变更类型: FULL_UPDATE(全量更新), ADD(新增), REMOVE(移除)
     */
    private String changeType;

    /**
     * 权限版本号
     */
    private Long version;

    /**
     * 当前最新权限列表
     */
    private Set<String> permissions;

    /**
     * 变更时间戳
     */
    private Long timestamp;

    /**
     * 变更描述
     */
    private String message;
}
