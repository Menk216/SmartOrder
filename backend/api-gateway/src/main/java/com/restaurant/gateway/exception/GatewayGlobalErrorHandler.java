package com.restaurant.gateway.exception;

import io.netty.handler.timeout.ReadTimeoutException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.ConnectException;
import java.net.UnknownHostException;
import java.nio.channels.ClosedChannelException;
import java.util.concurrent.TimeoutException;

/**
 * Bộ xử lý ngoại lệ tập trung của API Gateway, trả về JSON chuẩn hóa khi gặp lỗi định tuyến hoặc kết nối downstream.
 */
@Component
@Order(-2)
@RequiredArgsConstructor
@Slf4j
public class GatewayGlobalErrorHandler implements ErrorWebExceptionHandler {

    private final GatewayJsonErrorWriter errorWriter;

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        if (exchange.getResponse().isCommitted()) {
            return Mono.error(ex);
        }

        HttpStatus status;
        String message;

        if (ex instanceof ResponseStatusException rse) {
            HttpStatusCode statusCode = rse.getStatusCode();
            status = HttpStatus.resolve(statusCode.value());
            if (status == null) {
                status = HttpStatus.INTERNAL_SERVER_ERROR;
            }
            message = status == HttpStatus.NOT_FOUND
                    ? "Không tìm thấy đường dẫn API phù hợp trên API Gateway."
                    : (rse.getReason() != null ? rse.getReason() : status.getReasonPhrase());
        } else if (hasCause(ex, ConnectException.class)
                || hasCause(ex, UnknownHostException.class)
                || hasCause(ex, ClosedChannelException.class)) {
            status = HttpStatus.SERVICE_UNAVAILABLE;
            message = "Dịch vụ đích hiện không khả dụng. Vui lòng thử lại sau ít phút.";
        } else if (hasCause(ex, TimeoutException.class) || hasCause(ex, ReadTimeoutException.class)) {
            status = HttpStatus.GATEWAY_TIMEOUT;
            message = "Dịch vụ đích phản hồi quá thời gian quy định.";
        } else {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
            message = "Lỗi nội bộ tại API Gateway khi xử lý yêu cầu.";
        }

        String path = exchange.getRequest().getURI().getRawPath();
        log.error("Lỗi tại API Gateway [{}] trên đường dẫn {}: {}", status.value(), path, ex.getMessage());

        return errorWriter.writeError(exchange.getResponse(), path, status, message);
    }

    private boolean hasCause(Throwable throwable, Class<? extends Throwable> targetType) {
        Throwable current = throwable;
        int depth = 0;
        while (current != null && depth < 12) {
            if (targetType.isInstance(current)) {
                return true;
            }
            current = current.getCause();
            depth++;
        }
        return false;
    }
}
