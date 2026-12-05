package com.ares.shop.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.*;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;

@Configuration
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    SecurityFilterChain chain(HttpSecurity http, JwtFilter jwtFilter, @Value("${app.frontend-url}") String frontend,
                              @Value("${app.frontend-origins:}") String extraOrigins) throws Exception {
        // API stateless (JWT trong header) => tắt CSRF toàn cục; webhook/IPN cũng không dùng cookie.
        http.csrf(c -> c.disable())
            .headers(h -> h.frameOptions(f -> f.sameOrigin())
                    .referrerPolicy(r -> r.policy(org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN)))
            .cors(c -> c.configurationSource(cors(frontend, extraOrigins)))
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            .authorizeHttpRequests(a -> a
                // Webhook / IPN / return URL của cổng thanh toán: công khai, tự xác thực bằng chữ ký / API key
                .requestMatchers("/api/payment/webhook/**", "/api/payment/momo/ipn", "/api/payment/vnpay/ipn",
                                 "/api/payment/momo/return", "/api/payment/vnpay/return",
                                 "/api/payment/zalopay/return", "/api/payment/zalopay/ipn",
                                 "/api/payment/onepay/return",
                                 "/api/payment/giftcard/zalopay/return", "/api/payment/giftcard/onepay/return",
                                 "/api/payment/status/**", "/api/payment/config",
                                 "/api/payment/momo/create-url", "/api/payment/vnpay/create-url", "/api/payment/vietqr/**",
                                 "/api/payment/sandbox-confirm/**").permitAll()
                .requestMatchers("/api/auth/refresh", "/api/auth/verify-email/**").authenticated()
                .requestMatchers("/api/auth/**", "/api/public/**", "/api/chat/**", "/api/newsletter", "/h2-console/**", "/error", "/uploads/**",
                                 "/actuator/health", "/actuator/info", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/products/**", "/api/auctions/**", "/api/brands/**", "/api/promotions/**", "/api/options", "/api/categories", "/api/flash-sales", "/api/banners", "/api/shipping/**", "/api/warranty").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/promotions/check").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/admin/permissions").hasAnyRole("ADMIN", "STAFF")
                .requestMatchers("/api/admin/hr/manage/**",
                                 "/api/admin/permissions/**", "/api/admin/jobs/**", "/api/admin/appearance/**", "/api/admin/media-layout/**",
                                 "/api/admin/staff", "/api/admin/staff/**", "/api/admin/reports/**", "/api/admin/audit", "/api/admin/bots/**").hasRole("ADMIN")
                .requestMatchers("/api/admin/**").hasAnyRole("ADMIN", "STAFF")
                .anyRequest().authenticated())
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    private CorsConfigurationSource cors(String frontend, String extraOrigins) {
        var cfg = new CorsConfiguration();
        var origins = new LinkedHashSet<String>();
        origins.add(frontend);
        if ("http://localhost:5173".equals(frontend)) {
            origins.addAll(List.of("http://localhost:4173", "http://localhost:5174",
                    "http://localhost:5176", "http://localhost:5177",
                    "http://127.0.0.1:5173", "http://127.0.0.1:4173",
                    "http://127.0.0.1:5174", "http://127.0.0.1:5176", "http://127.0.0.1:5177"));
        }
        Arrays.stream(extraOrigins.split(",")).map(String::trim)
                .filter(origin -> !origin.isEmpty() && !"*".equals(origin)).forEach(origins::add);
        cfg.setAllowedOrigins(List.copyOf(origins));
        cfg.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cfg.setAllowedHeaders(List.of("*"));
        var src = new UrlBasedCorsConfigurationSource();
        src.registerCorsConfiguration("/**", cfg);
        return src;
    }
}
