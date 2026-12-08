package com.restaurant.gateway.security;

/**
 * Các hằng số thuộc tính và header xác thực được dùng nội bộ và truyền tiếp từ API Gateway.
 */
public final class GatewaySecurityConstants {

    public static final String ATTR_AUTH_USER = "GATEWAY_AUTHENTICATED_USER";

    public static final String HEADER_USER_ID = "X-Auth-User-Id";
    public static final String HEADER_USERNAME = "X-Auth-Username";
    public static final String HEADER_USER_ROLE = "X-Auth-Role";

    private GatewaySecurityConstants() {
    }
}
