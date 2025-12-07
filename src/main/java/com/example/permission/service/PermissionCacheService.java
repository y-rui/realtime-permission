package com.example.permission.service;

import com.example.permission.entity.PermissionChangeMessage;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 权限缓存服务 - 基于Redis
 * 
 * 提供权限数据的缓存读写、版本管理和变更消息发布功能。
 * 支持集群环境下的缓存一致性。
 */
@Slf4j
@Service
public class PermissionCacheService {

    private static final String PERMISSION_KEY_PREFIX = "user:permission:";
    private static final String VERSION_KEY_PREFIX = "user:permission:version:";

    private final RedisTemplate<String, Object> redisTemplate;
    private final ChannelTopic permissionUpdateTopic;
    private final ObjectMapper objectMapper;

    @Value("${permission.cache-expire-seconds:3600}")
    private long cacheExpireSeconds;

    public PermissionCacheService(RedisTemplate<String, Object> redisTemplate,
            ChannelTopic permissionUpdateTopic,
            ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.permissionUpdateTopic = permissionUpdateTopic;
        this.objectMapper = objectMapper;
    }

    /**
     * 获取用户权限缓存
     * 
     * @param userId 用户ID
     * @return 权限集合，如果缓存不存在返回null
     */
    @SuppressWarnings("unchecked")
    public Set<String> getUserPermissions(String userId) {
        String key = PERMISSION_KEY_PREFIX + userId;
        try {
            Object permissions = redisTemplate.opsForValue().get(key);
            if (permissions instanceof Set) {
                return (Set<String>) permissions;
            }
            return null;
        } catch (Exception e) {
            log.error("获取用户 {} 权限缓存失败", userId, e);
            return null;
        }
    }

    /**
     * 设置用户权限缓存
     * 
     * @param userId      用户ID
     * @param permissions 权限集合
     */
    public void setUserPermissions(String userId, Set<String> permissions) {
        String key = PERMISSION_KEY_PREFIX + userId;
        try {
            redisTemplate.opsForValue().set(key, permissions, cacheExpireSeconds, TimeUnit.SECONDS);
            log.debug("已更新用户 {} 的权限缓存", userId);
        } catch (Exception e) {
            log.error("设置用户 {} 权限缓存失败", userId, e);
        }
    }

    /**
     * 删除用户权限缓存
     * 
     * @param userId 用户ID
     */
    public void deleteUserPermissions(String userId) {
        String key = PERMISSION_KEY_PREFIX + userId;
        try {
            redisTemplate.delete(key);
            log.debug("已删除用户 {} 的权限缓存", userId);
        } catch (Exception e) {
            log.error("删除用户 {} 权限缓存失败", userId, e);
        }
    }

    /**
     * 获取用户权限版本号
     */
    public Long getPermissionVersion(String userId) {
        String key = VERSION_KEY_PREFIX + userId;
        Object version = redisTemplate.opsForValue().get(key);
        return version != null ? Long.parseLong(version.toString()) : 0L;
    }

    /**
     * 递增并返回用户权限版本号
     */
    public Long incrementPermissionVersion(String userId) {
        String key = VERSION_KEY_PREFIX + userId;
        return redisTemplate.opsForValue().increment(key);
    }

    /**
     * 发布权限变更消息
     * 
     * 通过Redis Pub/Sub发布消息，所有订阅该频道的服务节点都会收到。
     * 
     * @param userId      用户ID
     * @param changeType  变更类型
     * @param permissions 最新权限列表
     * @param message     变更描述
     */
    public void publishPermissionChange(String userId, String changeType,
            Set<String> permissions, String message) {
        try {
            Long version = incrementPermissionVersion(userId);

            PermissionChangeMessage changeMessage = PermissionChangeMessage.builder()
                    .userId(userId)
                    .changeType(changeType)
                    .version(version)
                    .permissions(permissions)
                    .timestamp(System.currentTimeMillis())
                    .message(message)
                    .build();

            String json = objectMapper.writeValueAsString(changeMessage);
            redisTemplate.convertAndSend(permissionUpdateTopic.getTopic(), json);

            log.info("已发布用户 {} 的权限变更消息, 类型: {}, 版本: {}", userId, changeType, version);

        } catch (JsonProcessingException e) {
            log.error("序列化权限变更消息失败", e);
        } catch (Exception e) {
            log.error("发布权限变更消息失败", e);
        }
    }
}
