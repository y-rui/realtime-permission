package com.example.permission;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 实时权限更新模块启动类
 */
@SpringBootApplication
@MapperScan("com.example.permission.mapper")
public class RealtimePermissionApplication {

    public static void main(String[] args) {
        SpringApplication.run(RealtimePermissionApplication.class, args);
    }
}
