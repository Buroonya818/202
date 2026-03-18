package com.cpt202.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

/**
 * 西交利物浦大学项目管理系统 - 后端启动类
 * 
 * 🌟 核心功能：
 * - 自动扫描 com.cpt202.backend 及其子包下的所有组件
 * - 启用Spring Boot自动配置（Web/JPA/H2/Validation）
 * - 启动内嵌Tomcat服务器（默认8080端口）
 * - 触发CommandLineRunner初始化JSON数据
 * 
 * 💡 启动后访问：
 * - API文档: http://localhost:8080
 * - H2控制台: http://localhost:8080/h2-console
 * - 健康检查: http://localhost:8080/actuator/health (需添加actuator依赖)
 */
@SpringBootApplication
@ComponentScan(basePackages = {"com.cpt202.backend"})
public class BackendApplication {

    public static void main(String[] args) {
        // 启动Spring Boot应用（自动配置所有依赖）
        SpringApplication.run(BackendApplication.class, args);
        
        System.out.println("\n" +
            "╔══════════════════════════════════════════════════════════════╗\n" +
            "║  西交利物浦大学项目管理系统 - 后端服务已启动!              ║\n" +
            "║                                                              ║\n" +
            "║  访问地址: http://localhost:8080                          ║\n" +
            "║  H2数据库: http://localhost:8080/h2-console               ║\n" +
            "║  JSON数据: src/main/resources/data/                       ║\n" +
            "║                                                              ║\n" +
            "║  依赖已激活:                                              ║\n" +
            "║   1. Spring Web (REST API)                                  ║\n" +
            "║   2. Spring Data JPA (自动建表/CRUD)                        ║\n" +
            "║   3. H2 Database (文件存储: ./data/appdb.mv.db)            ║\n" +
            "║   4. Lombok (自动生成getter/setter)                         ║\n" +
            "║   5. Validation (参数校验)                                  ║\n" +
            "╚══════════════════════════════════════════════════════════════╝\n");
    }
}