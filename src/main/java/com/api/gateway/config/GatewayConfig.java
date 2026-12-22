package com.api.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {

    @Value("${COMPLAINT_SERVICE_URL:http://localhost:1011}")
    private String complaintServiceUrl;

    @Value("${ESCALATION_SERVICE_URL:http://localhost:1012}")
    private String escalationServiceUrl;

    @Value("${DOCUMENT_SERVICE_URL:http://localhost:1013}")
    private String documentServiceUrl;

    @Value("${NOTIFICATION_SERVICE_URL:http://localhost:1014}")
    private String notificationServiceUrl;

    @Value("${USER_SERVICE_URL:http://localhost:1015}")
    private String userServiceUrl;

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("complaint-service-programmatic", r -> r
                        .path("/api/complaints", "/api/complaints/**",
                                "/api/v1/complaints", "/api/v1/complaints/**",
                                "/api/v1/categories/**")
                        .filters(f -> f.addResponseHeader("X-Routed-By", "upgrievance-api-gateway"))
                        .uri(complaintServiceUrl))
                .route("escalation-service-programmatic", r -> r
                        .path("/api/v1/escalations/**", "/api/v1/authorities/**")
                        .filters(f -> f.addResponseHeader("X-Routed-By", "upgrievance-api-gateway"))
                        .uri(escalationServiceUrl))
                .route("document-service-programmatic", r -> r
                        .path("/api/v1/documents/**", "/api/v1/evidences/**", "/api/v1/applications/**", "/api/v1/reports/**")
                        .filters(f -> f.addResponseHeader("X-Routed-By", "upgrievance-api-gateway"))
                        .uri(documentServiceUrl))
                .route("notification-tracking-service-programmatic", r -> r
                        .path("/api/v1/tracking/**", "/api/v1/notifications/**", "/api/v1/dashboard/**", "/api/v1/notification-preferences/**")
                        .filters(f -> f.addResponseHeader("X-Routed-By", "upgrievance-api-gateway"))
                        .uri(notificationServiceUrl))
                .route("user-service-programmatic", r -> r
                        .path("/api/v1/users/**", "/api/v1/citizens/**", "/api/v1/officers/**", "/api/v1/admin/**")
                        .filters(f -> f.addResponseHeader("X-Routed-By", "upgrievance-api-gateway"))
                        .uri(userServiceUrl))
                .build();
    }
}