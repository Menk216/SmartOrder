package com.restaurant.gateway.exception;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Thành phần dùng chung để kết xuất phản hồi lỗi JSON chuẩn hóa tại API Gateway.
 */
@Component
@RequiredArgsConstructor
public class GatewayJsonErrorWriter {

    private final ObjectMapper objectMapper;

    /**
     * Ghi phản hồi lỗi JSON chuẩn hóa trực tiếp vào phản hồi hiện tại của exchange.
     */
    public Mono<Void> writeError(ServerWebExchange exchange, HttpStatus status, String message) {
        String path = exchange.getRequest().getPath().pathWithinApplication().value();
        return writeError(exchange.getResponse(), path, status, message);
    }

    /**
     * Ghi phản hồi lỗi JSON chuẩn hóa trực tiếp vào đối tượng ServerHttpResponse chỉ định.
     */
    public Mono<Void> writeError(ServerHttpResponse response, String path, HttpStatus status, String message) {
        if (response.isCommitted()) {
            return Mono.empty();
        }

        response.setStatusCode(status);
        response.getHeaders().setContentType(new MediaType(MediaType.APPLICATION_JSON, StandardCharsets.UTF_8));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        body.put("path", path);

        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(body);
        } catch (JsonProcessingException ex) {
            bytes = ("{\"status\":" + status.value() + ",\"message\":\"" + status.getReasonPhrase() + "\"}")
                    .getBytes(StandardCharsets.UTF_8);
        }

        DataBuffer buffer = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(buffer));
    }
}
