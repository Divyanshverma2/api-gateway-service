package com.api.gateway.filter;

import java.util.UUID;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

@Component
@Slf4j
public class LoggingFilter implements GlobalFilter, Ordered {

    private static final String CORRELATION_ID_HEADER = "X-Correlation-Id";
    private static final String START_TIME_ATTR = "gatewayStartTime";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String correlationId = exchange.getRequest().getHeaders().getFirst(CORRELATION_ID_HEADER);
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }

        final String finalCorrelationId = correlationId;
        exchange.getAttributes().put(START_TIME_ATTR, System.currentTimeMillis());

        ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                .header(CORRELATION_ID_HEADER, finalCorrelationId)
                .build();

        ServerWebExchange mutatedExchange = exchange.mutate().request(mutatedRequest).build();
        mutatedExchange.getResponse().getHeaders().set(CORRELATION_ID_HEADER, finalCorrelationId);

        log.info("Incoming request [{}] {} {}",
                finalCorrelationId,
                mutatedRequest.getMethod(),
                mutatedRequest.getURI().getPath());

        return chain.filter(mutatedExchange).then(Mono.fromRunnable(() -> {
            Long startTime = mutatedExchange.getAttribute(START_TIME_ATTR);
            long elapsed = startTime != null ? System.currentTimeMillis() - startTime : 0L;
            ServerHttpResponse response = mutatedExchange.getResponse();
            log.info("Completed request [{}] {} {} -> status={} ({} ms)",
                    finalCorrelationId,
                    mutatedRequest.getMethod(),
                    mutatedRequest.getURI().getPath(),
                    response.getStatusCode(),
                    elapsed);
        }));
    }

    @Override
    public int getOrder() {
        return -100;
    }
}