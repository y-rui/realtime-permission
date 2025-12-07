package com.example.permission.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 权限变更审计日志实体
 */
@Data
@TableName("permission_audit_log")
public class PermissionAuditLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 被修改权限的用户ID
     */
    private String userId;

    /**
     * 操作人ID（管理员）
     */
    private String operatorId;

    /**
     * 操作类型: ADD, REMOVE, UPDATE
     */
    private String operationType;

    /**
     * 变更前的权限列表(JSON格式)
     */
    private String permissionsBefore;

    /**
     * 变更后的权限列表(JSON格式)
     */
    private String permissionsAfter;

    /**
     * 变更描述
     */
    private String description;

    /**
     * 操作时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 客户端IP
     */
    private String clientIp;
}
