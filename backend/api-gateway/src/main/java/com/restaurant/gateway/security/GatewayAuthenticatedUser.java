package com.restaurant.gateway.security;

/**
 * Thông tin danh tính người dùng đã được xác thực JWT thành công tại biên API Gateway.
 */
public record GatewayAuthenticatedUser(Long userId, String username, String role) {

    /**
     * Khóa định danh người dùng đã xác thực dùng cho bộ giới hạn tần suất request.
     */
    public String rateLimitIdentity() {
        return userId != null ? "user:" + userId : "user:" + username;
    }
}
