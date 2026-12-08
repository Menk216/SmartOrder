package com.restaurant.catalog.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

/**
 * Bộ lọc xác thực JWT stateless cho Catalog Service.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtParser userParser;
    private final JwtParser internalParser;

    public JwtAuthenticationFilter(@Value("${jwt.secret}") String userSecret,
                                   @Value("${INTERNAL_JWT_SECRET:}") String internalSecret) {
        userParser = parser(userSecret);
        internalParser = parser(StringUtils.hasText(internalSecret) ? internalSecret : userSecret);
    }

    private JwtParser parser(String secret) {
        return Jwts.parser().verifyWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8))).build();
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        final String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        final String token = authHeader.substring(7);
        try {
            boolean internalRequest = request.getRequestURI().substring(request.getContextPath().length())
                    .startsWith("/api/v1/internal/");
            Claims claims = (internalRequest ? internalParser : userParser).parseSignedClaims(token).getPayload();

            String username = claims.getSubject();
            String role = (String) claims.get("role");

            if (username != null && internalRequest == "INTERNAL_BOOKING".equals(role)
                    && SecurityContextHolder.getContext().getAuthentication() == null) {
                SimpleGrantedAuthority authority = new SimpleGrantedAuthority("ROLE_" + role);
                UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                        username,
                        null,
                        Collections.singletonList(authority)
                );
                authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authToken);
            }
        } catch (Exception ignored) {
            // Không ném lỗi tại filter, endpoint bảo vệ sẽ tự động yêu cầu xác thực
        }

        filterChain.doFilter(request, response);
    }
}
