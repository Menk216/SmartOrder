package com.restaurant.catalog;

import com.restaurant.realtime.outbox.OutboxConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

/**
 * Service 2: Catalog & Dining Table Service (Port 8082)
 * Quản lý thực đơn ẩm thực Việt Nam, bàn ăn, mã QR và tải ảnh Cloudinary.
 */
@SpringBootApplication
@Import(OutboxConfiguration.class)
public class CatalogTableServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CatalogTableServiceApplication.class, args);
    }
}
