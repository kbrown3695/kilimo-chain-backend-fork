package com.kilimochain.api.config;

import com.kilimochain.api.security.JwtFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.util.matcher.IpAddressMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

        private final JwtFilter jwtFilter;

        @Value("${ussd.allowed-ips}")
        private String ussdAllowedIpsRaw;

        private AuthorizationManager<RequestAuthorizationContext> ussdIpPolicy() {
                return (authentication, context) -> {
                        List<IpAddressMatcher> matchers = Arrays.stream(ussdAllowedIpsRaw.split(","))
                                        .map(String::trim)
                                        .map(IpAddressMatcher::new)
                                        .toList();
                        boolean allowed = matchers.stream().anyMatch(m -> m.matches(context.getRequest()));
                        return new AuthorizationDecision(allowed);
                };
        }

        @Bean
        public CorsConfigurationSource corsConfigurationSource() {
                CorsConfiguration config = new CorsConfiguration();
                config.setAllowedOrigins(Arrays.asList(
                                "http://localhost:5173",
                                "http://localhost:5174",
                                "http://127.0.0.1:5173",
                                "http://127.0.0.1:5174"));
                config.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
                config.setAllowedHeaders(Arrays.asList("*"));
                config.setExposedHeaders(Arrays.asList("Authorization", "Content-Type"));
                config.setAllowCredentials(true);
                config.setMaxAge(3600L);

                UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
                source.registerCorsConfiguration("/**", config);
                return source;
        }

        @Bean
        public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
                http
                                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                                .csrf(csrf -> csrf.disable())
                                .sessionManagement(session -> session
                                                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                                // ── NEW: JSON 401/403 instead of HTML /error ──────────
                                .exceptionHandling(ex -> ex
                                                .authenticationEntryPoint((req, res, e) -> {
                                                        res.setStatus(401);
                                                        res.setContentType("application/json");
                                                        res.getWriter().write("{\"error\":\"unauthorized\"}");
                                                })
                                                .accessDeniedHandler((req, res, e) -> {
                                                        res.setStatus(403);
                                                        res.setContentType("application/json");
                                                        res.getWriter().write("{\"error\":\"forbidden\"}");
                                                }))

                                .authorizeHttpRequests(auth -> auth

                                                // ── Fully public ──────────────────────────────
                                                .requestMatchers("/api/auth/login", "/api/auth/register").permitAll()
                                                .requestMatchers("/api/auth/refresh", "/api/auth/logout").permitAll() // NEW
                                                .requestMatchers("/api/auth/change-password").authenticated()

                                                // ── 2FA endpoints ─────────────────────────────
                                                .requestMatchers("/api/auth/2fa/setup").authenticated()
                                                .requestMatchers("/api/auth/2fa/verify").authenticated()
                                                .requestMatchers("/api/auth/2fa/disable").authenticated()
                                                .requestMatchers("/api/auth/2fa/status").authenticated()
                                                .requestMatchers("/api/auth/2fa/validate").permitAll() // uses temp
                                                                                                       // token

                                                .requestMatchers("/api/admin/2fa/setup").authenticated()
                                                .requestMatchers("/api/admin/2fa/verify").authenticated()
                                                .requestMatchers("/api/admin/2fa/disable").authenticated()
                                                .requestMatchers("/api/admin/2fa/status").authenticated()
                                                .requestMatchers("/api/admin/2fa/validate").permitAll()

                                                // ── USSD (IP-gated) ───────────────────────────
                                                .requestMatchers("/ussd/**").access(ussdIpPolicy())

                                                // ── Payment callback ──────────────────────────
                                                .requestMatchers("/api/mpesa/callback").permitAll()

                                                // ── Admin auth ────────────────────────────────
                                                .requestMatchers("/api/admin/login").permitAll()
                                                .requestMatchers("/api/admin/register").permitAll()

                                                // ── Public reads only ─────────────────────────
                                                .requestMatchers(HttpMethod.GET, "/api/market-prices/**").permitAll()
                                                .requestMatchers(HttpMethod.GET, "/api/harvests/**").permitAll()
                                                .requestMatchers(HttpMethod.GET, "/api/farmers/**").permitAll()

                                                // ── Error page (so 5xx renders cleanly) ───────
                                                .requestMatchers("/error").permitAll() // NEW

                                                // ── Admin buyer list ──────────────────────────
                                                .requestMatchers(HttpMethod.GET, "/api/admin/buyers/**")
                                                .hasAnyRole("SUPER_ADMIN", "COOPERATIVE_MANAGER")

                                                // ── Cooperative managers + super admins ───────
                                                .requestMatchers("/api/admin/analytics/**")
                                                .hasAnyRole("SUPER_ADMIN", "COOPERATIVE_MANAGER")
                                                .requestMatchers("/api/admin/sms-logs/**")
                                                .hasAnyRole("SUPER_ADMIN", "COOPERATIVE_MANAGER")
                                                .requestMatchers("/api/admin/activity-logs/**")
                                                .hasAnyRole("SUPER_ADMIN", "COOPERATIVE_MANAGER")
                                                .requestMatchers(HttpMethod.POST, "/api/market-prices/**")
                                                .hasAnyRole("SUPER_ADMIN", "COOPERATIVE_MANAGER")
                                                .requestMatchers(HttpMethod.PUT, "/api/market-prices/**")
                                                .hasAnyRole("SUPER_ADMIN", "COOPERATIVE_MANAGER")
                                                .requestMatchers(HttpMethod.DELETE, "/api/market-prices/**")
                                                .hasAnyRole("SUPER_ADMIN", "COOPERATIVE_MANAGER")

                                                // ── Super admin only ──────────────────────────
                                                .requestMatchers("/api/admin/**").hasRole("SUPER_ADMIN")

                                                // ── Any other request needs a valid JWT ───────
                                                .anyRequest().authenticated())

                                // ── CORS preflight must not require auth ──────────────
                                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

                return http.build();
        }

        @Bean
        public PasswordEncoder passwordEncoder() {
                return new BCryptPasswordEncoder();
        }
}