package com.example.permission.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * 异步配置 - 启用异步任务支持
 */
@Configuration
@EnableAsync
public class AsyncConfig {
    // 使用默认的SimpleAsyncTaskExecutor
    // 如需自定义线程池，可以在此配置
}
