package com.example.permission.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.permission.entity.PermissionAuditLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 权限审计日志Mapper
 */
@Mapper
public interface PermissionAuditLogMapper extends BaseMapper<PermissionAuditLog> {
}
