package com.api.gateway.filter;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import com.api.gateway.util.JwtUtil;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    private final JwtUtil jwtUtil;

    @Value("${app.jwt.auth-required:false}")
    private boolean authRequired;

    @Value("${app.jwt.open-paths:/api/v1/users,/api/v1/citizens/register,/actuator/health}")
    private List<String> openPaths;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        if (HttpMethod.OPTIONS.equals(request.getMethod()) || isOpenPath(path)) {
            return chain.filter(exchange);
        }

        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            if (!authRequired) {
                return chain.filter(exchange);
            }
            log.warn("Missing or invalid Authorization header for path={}", path);
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }

        String token = authHeader.substring(7).trim();
        if (!jwtUtil.isTokenValid(token)) {
            if (!authRequired) {
                return chain.filter(exchange);
            }
            log.warn("Invalid or expired JWT for path={}", path);
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }

        try {
            String subject = jwtUtil.extractSubject(token);
            String role = jwtUtil.extractRole(token);

            ServerHttpRequest enrichedRequest = request.mutate()
                    .header("X-Authenticated-User", subject != null ? subject : "")
                    .header("X-Authenticated-Role", role)
                    .build();

            return chain.filter(exchange.mutate().request(enrichedRequest).build());
        } catch (Exception ex) {
            if (!authRequired) {
                return chain.filter(exchange);
            }
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }
    }

    private boolean isOpenPath(String path) {
        if (openPaths == null) {
            return false;
        }
        return openPaths.stream().anyMatch(path::startsWith);
    }

    @Override
    public int getOrder() {
        return -50;
    }
}