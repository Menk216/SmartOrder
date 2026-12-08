package com.restaurant.booking.realtime;

import com.restaurant.booking.security.JwtTokenParser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;

import java.security.Principal;
import java.time.Instant;
import java.util.List;
import java.util.Set;

@RequiredArgsConstructor
class RealtimeStompAccess implements ChannelInterceptor {
    static final String ORDERS_TOPIC = "/topic/" + OrdersPublisher.ROUTING_KEY;
    static final String TABLES_TOPIC = "/topic/smartorder.tables.changed";
    private static final Set<String> STAFF_ROLES = Set.of("STAFF", "ADMIN");

    private final JwtTokenParser tokenParser;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor headers = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (headers == null || headers.getCommand() == null) {
            return message;
        }

        switch (headers.getCommand()) {
            case CONNECT, STOMP -> {
                authenticate(headers);
                keepHeaders(headers, Set.of("accept-version", "heart-beat"));
            }
            case SUBSCRIBE -> {
                String destination = headers.getDestination();
                String id = headers.getSubscriptionId();
                boolean tables = TABLES_TOPIC.equals(destination) && "tables".equals(id);
                boolean orders = ORDERS_TOPIC.equals(destination) && "orders".equals(id) && isStaff(headers.getUser());
                if (!tables && !orders) {
                    throw new AccessDeniedException("Không có quyền đăng ký kênh cập nhật này.");
                }
                // Chỉ chuyển tiếp header cần thiết. Các tùy chọn tạo hàng đợi thuộc về máy chủ.
                keepHeaders(headers, Set.of("destination", "id", "receipt"));
            }
            case UNSUBSCRIBE -> keepHeaders(headers, Set.of("id", "receipt"));
            case DISCONNECT -> keepHeaders(headers, Set.of("receipt"));
            default -> throw new AccessDeniedException("Kết nối này chỉ hỗ trợ nhận cập nhật.");
        }
        return message;
    }

    private void authenticate(StompHeaderAccessor headers) {
        String authorization = headers.getFirstNativeHeader("Authorization");
        if (authorization == null) {
            return;
        }
        try {
            if (authorization.startsWith("Bearer ")) {
                Claims claims = tokenParser.parse(authorization.substring(7));
                if (claims.getSubject() != null && claims.getExpiration() != null) {
                    headers.setUser(new RealtimePrincipal(
                            claims.getSubject(), claims.get("role", String.class), claims.getExpiration().toInstant()));
                    return;
                }
            }
        } catch (JwtException | IllegalArgumentException ignored) {
            // Không đưa thông tin token vào khung lỗi STOMP.
        } finally {
            headers.removeNativeHeader("Authorization");
        }
        throw new AccessDeniedException("Phiên đăng nhập hết hạn hoặc không hợp lệ.");
    }

    private void keepHeaders(StompHeaderAccessor headers, Set<String> allowed) {
        for (String name : headers.toNativeHeaderMap().keySet()) {
            if (allowed.contains(name)) {
                // Ép mỗi header về một giá trị để Spring và RabbitMQ dùng cùng một đích.
                List<String> values = headers.getNativeHeader(name);
                headers.setNativeHeader(name, values == null || values.isEmpty() ? null : values.get(0));
            } else {
                headers.removeNativeHeader(name);
            }
        }
    }

    static boolean isStaff(Principal user) {
        return user instanceof RealtimePrincipal principal && principal.role() != null
                && STAFF_ROLES.contains(principal.role()) && principal.expiresAt().isAfter(Instant.now());
    }

    record RealtimePrincipal(String getName, String role, Instant expiresAt) implements Principal {}
}
