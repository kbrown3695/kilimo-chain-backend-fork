package com.kilimochain.api.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;

    // Endpoints a pending-2FA token IS allowed to hit.
    private static final List<String> TEMP_TOKEN_ALLOWLIST = List.of(
            "/api/auth/2fa/validate",
            "/api/admin/2fa/validate");

    // Endpoints that may be called without an access token AND without
    // turning "no Authorization header" into a 401. Public endpoints only.
    private static final List<String> PUBLIC_PATHS = List.of(
            "/api/auth/login",
            "/api/auth/register",
            "/api/auth/refresh", // refresh uses its own token in the body
            "/api/auth/logout",
            "/api/auth/2fa/validate",
            "/api/admin/login",
            "/api/admin/register",
            "/api/admin/refresh", // refresh uses its own token in the body
            "/api/admin/2fa/validate",
            "/api/harvests",
            "/api/market-prices",
            "/api/farmers",
            "/api/mpesa/callback",
            "/error");

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain)
            throws ServletException, IOException {

        // CORS preflight — never has Authorization, must pass through.
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        String authHeader = request.getHeader("Authorization");

        // No token at all.
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            if (isPublic(request.getRequestURI())) {
                filterChain.doFilter(request, response);
            } else {
                write401(response, "unauthorized");
            }
            return;
        }

        // Token present — it must be valid AND be an access token.
        String token = authHeader.substring(7);
        Claims claims;
        try {
            claims = jwtUtil.parseClaims(token); // throws on expired/invalid
        } catch (ExpiredJwtException e) {
            log.debug("Expired JWT on {}: {}", request.getRequestURI(), e.getMessage());
            write401(response, "token_expired");
            return;
        } catch (JwtException | IllegalArgumentException e) {
            log.warn("Invalid JWT on {}: {}", request.getRequestURI(), e.getMessage());
            write401(response, "invalid_token");
            return;
        }

        String type = (String) claims.get("type");

        // Refresh tokens must never be accepted as access tokens.
        if ("refresh".equals(type)) {
            log.warn("Refresh token used as access token on {}", request.getRequestURI());
            write401(response, "invalid_token");
            return;
        }

        // Pending-2FA temp tokens: only the allowlist.
        boolean pending = Boolean.TRUE.equals(claims.get("pending2fa"));
        if (pending && !TEMP_TOKEN_ALLOWLIST.contains(request.getRequestURI())) {
            log.warn("Pending-2FA token tried to access {} — rejected", request.getRequestURI());
            write401(response, "PENDING_2FA");
            return;
        }

        // Build the authenticated context.
        String email = claims.getSubject();
        String role = (String) claims.get("role");
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                email,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + role)));
        SecurityContextHolder.getContext().setAuthentication(auth);

        filterChain.doFilter(request, response);
    }

    private boolean isPublic(String path) {
        return PUBLIC_PATHS.stream().anyMatch(path::equals);
    }

    private void write401(HttpServletResponse res, String code) throws IOException {
        res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        res.setContentType("application/json");
        res.getWriter().write("{\"error\":\"" + code + "\"}");
    }
}