package com.restaurant.registry;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/**
 * Máy chủ đăng ký và khám phá dịch vụ (Netflix Eureka Server - Cổng 8761).
 * Quản lý danh sách các instance của microservices phục vụ cân bằng tải động.
 */
@SpringBootApplication
@EnableEurekaServer
public class ServiceRegistryApplication {

    public static void main(String[] args) {
        SpringApplication.run(ServiceRegistryApplication.class, args);
    }
}
