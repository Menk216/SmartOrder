package com.restaurant.booking.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.web.client.RestClientBuilderConfigurer;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

/**
 * Cấu hình RestClient gọi nội bộ sang Catalog & Table Service
 * qua Service Discovery (Eureka) + Spring Cloud LoadBalancer.
 */
@Configuration
public class RestClientConfig {

    @Value("${services.catalog.url:http://catalog-table-service}")
    private String catalogServiceUrl;

    @Value("${services.catalog.load-balanced:true}")
    private boolean loadBalanced;

    @Value("${services.catalog.connect-timeout-ms:2000}")
    private int connectTimeoutMs;

    @Value("${services.catalog.read-timeout-ms:5000}")
    private int readTimeoutMs;

    /**
     * Bean RestClient.Builder mặc định (không gắn @LoadBalanced) để các thành phần hạ tầng
     * như Eureka Client giao tiếp trực tiếp với Registry Server mà không bị LoadBalancer chặn.
     */
    @Bean
    @Primary
    public RestClient.Builder plainRestClientBuilder(RestClientBuilderConfigurer configurer) {
        return configurer.configure(RestClient.builder());
    }

    /**
     * Bean RestClient.Builder có gắn @LoadBalanced để tự động phân giải tên dịch vụ logic qua Eureka.
     */
    @Bean
    @LoadBalanced
    public RestClient.Builder loadBalancedRestClientBuilder(RestClientBuilderConfigurer configurer) {
        return configurer.configure(RestClient.builder());
    }

    @Bean
    public RestClient catalogRestClient(
            @Qualifier("loadBalancedRestClientBuilder") RestClient.Builder loadBalancedBuilder,
            @Qualifier("plainRestClientBuilder") RestClient.Builder plainBuilder
    ) {
        String cleanUrl = (catalogServiceUrl != null && !catalogServiceUrl.isBlank())
                ? catalogServiceUrl.trim().replaceAll("/+$", "")
                : "http://catalog-table-service";

        // Dùng JdkClientHttpRequestFactory (java.net.http.HttpClient) để hỗ trợ đầy đủ HTTP PATCH
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(Math.max(100, connectTimeoutMs)))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofMillis(Math.max(100, readTimeoutMs)));

        RestClient.Builder selectedBuilder = loadBalanced ? loadBalancedBuilder.clone() : plainBuilder.clone();
        return selectedBuilder
                .requestFactory(requestFactory)
                .baseUrl(cleanUrl)
                .build();
    }
}
