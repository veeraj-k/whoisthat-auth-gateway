package com.whoisthat.auth.filter;

import com.whoisthat.auth.config.GatewayProperties;
import com.whoisthat.auth.util.JwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.Enumeration;

@Component
@RequiredArgsConstructor
@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
public class GatewayFilter extends OncePerRequestFilter {

    private final GatewayProperties gatewayProperties;
    private final RestTemplate restTemplate;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String path = request.getRequestURI();

        // Check if this is a gateway route
        if (path.startsWith("/api/v1/core/")) {
            // Validate JWT token for gateway routes
            String authHeader = request.getHeader("Authorization");
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.getWriter().write("Missing or invalid Authorization header");
                return;
            }

            String token = authHeader.substring(7);
            try {
                JwtUtil.validateToken(token);
                log.info("JWT validated for gateway route: {}", path);
            } catch (Exception e) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.getWriter().write("Invalid or expired token");
                return;
            }

            // Forward request to downstream service
            forwardRequest(request, response);
            return;
        }

        // For non-gateway routes, continue with normal filter chain
        filterChain.doFilter(request, response);
    }

    private void forwardRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            String targetUrl = gatewayProperties.getCoreServiceBaseUrl() + request.getRequestURI() + 
                             (request.getQueryString() != null ? "?" + request.getQueryString() : "");

            log.info("Forwarding {} request to: {}", request.getMethod(), targetUrl);

            // Create a new request using RestTemplate
            String method = request.getMethod();
            
            // For simplicity, we'll handle basic forwarding. In production, you might want to use
            // a more sophisticated HTTP client like WebClient for full request/response streaming
            ResponseEntity<String> downstreamResponse = restTemplate.exchange(
                targetUrl,
                HttpMethod.valueOf(method),
                createEntity(request),
                String.class
            );

            log.info("Downstream response status: {}", downstreamResponse.getStatusCode());

            // Copy response headers and status
            response.setStatus(downstreamResponse.getStatusCode().value());
            downstreamResponse.getHeaders().forEach((key, values) -> {
                // Skip problematic headers
                if (!"transfer-encoding".equalsIgnoreCase(key) && 
                    !"connection".equalsIgnoreCase(key) &&
                    !"keep-alive".equalsIgnoreCase(key)) {
                    values.forEach(value -> response.addHeader(key, value));
                }
            });

            // Copy response body with proper encoding
            String responseBody = downstreamResponse.getBody();
            if (responseBody != null) {
                response.setContentType(downstreamResponse.getHeaders().getFirst("Content-Type"));
                response.setCharacterEncoding("UTF-8");
                response.getWriter().write(responseBody);
                response.getWriter().flush();
            }

        } catch (Exception e) {
            log.error("Error forwarding request: {}", e.getMessage(), e);
            response.setStatus(HttpServletResponse.SC_BAD_GATEWAY);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Gateway error: " + e.getMessage() + "\"}");
        }
    }

    private HttpEntity<?> createEntity(HttpServletRequest request) throws IOException {
        HttpHeaders headers = new HttpHeaders();
        
        // Copy all headers except Host (which would be wrong for the target)
        Enumeration<String> headerNames = request.getHeaderNames();
        while (headerNames.hasMoreElements()) {
            String headerName = headerNames.nextElement();
            if (!"host".equalsIgnoreCase(headerName) && !"content-length".equalsIgnoreCase(headerName)) {
                headers.add(headerName, request.getHeader(headerName));
            }
        }

        // Handle request body for POST, PUT, PATCH
        Object body = null;
        if ("POST".equalsIgnoreCase(request.getMethod()) || 
            "PUT".equalsIgnoreCase(request.getMethod()) || 
            "PATCH".equalsIgnoreCase(request.getMethod())) {
            
            StringBuilder requestBody = new StringBuilder();
            BufferedReader reader = request.getReader();
            String line;
            while ((line = reader.readLine()) != null) {
                requestBody.append(line);
            }
            String bodyString = requestBody.toString();
            if (!bodyString.isEmpty()) {
                body = bodyString;
            }
        }

        return new HttpEntity<>(body, headers);
    }
}
