-- ============================================
-- 实时权限更新模块 - 数据库建表脚本
-- ============================================

-- 创建数据库（如果不存在）
CREATE DATABASE IF NOT EXISTS permission_db 
    DEFAULT CHARACTER SET utf8mb4 
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE permission_db;

-- ============================================
-- 权限审计日志表
-- 记录所有权限变更操作，用于审计和追溯
-- ============================================
CREATE TABLE IF NOT EXISTS permission_audit_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    user_id VARCHAR(64) NOT NULL COMMENT '被修改权限的用户ID',
    operator_id VARCHAR(64) NOT NULL COMMENT '操作人ID（管理员）',
    operation_type VARCHAR(32) NOT NULL COMMENT '操作类型: FULL_UPDATE, ADD, REMOVE',
    permissions_before TEXT COMMENT '变更前的权限列表(JSON格式)',
    permissions_after TEXT COMMENT '变更后的权限列表(JSON格式)',
    description VARCHAR(500) COMMENT '变更描述',
    client_ip VARCHAR(45) COMMENT '客户端IP',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    
    INDEX idx_user_id (user_id),
    INDEX idx_operator_id (operator_id),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci 
COMMENT='权限变更审计日志表';


-- ============================================
-- 示例：用户权限关联表（可选）
-- 如果您的系统尚未有权限表，可以参考此结构
-- ============================================
/*
CREATE TABLE IF NOT EXISTS user_permission (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    user_id VARCHAR(64) NOT NULL COMMENT '用户ID',
    permission_code VARCHAR(100) NOT NULL COMMENT '权限代码',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    
    UNIQUE INDEX uk_user_permission (user_id, permission_code),
    INDEX idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci 
COMMENT='用户权限关联表';
*/
