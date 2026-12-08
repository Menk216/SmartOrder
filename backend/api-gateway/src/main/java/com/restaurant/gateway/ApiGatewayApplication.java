package com.restaurant.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Điểm vào chính của dịch vụ API Gateway (Cổng 8080).
 * Tiếp nhận toàn bộ lưu lượng từ Frontend và định tuyến đến các Microservices phía sau.
 */
@SpringBootApplication
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
