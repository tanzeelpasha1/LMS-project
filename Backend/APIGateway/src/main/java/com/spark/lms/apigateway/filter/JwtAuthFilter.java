package com.spark.lms.apigateway.filter;

import com.spark.lms.apigateway.security.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.List;

@Component
public class JwtAuthFilter implements WebFilter {

    @Autowired
    private JwtUtil jwtUtil;

    // OPEN ENDPOINTS – NO AUTH REQUIRED
    private static final List<String> OPEN_API_PATHS = List.of(
            "/api/users/login",
            "/api/users/register"
    );

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {

        String path = exchange.getRequest().getURI().getPath();

        // Allow unprotected URLs
        if (isOpenPath(path)) {
            return chain.filter(exchange);
        }

        // Check for Authorization header
        String authHeader = exchange.getRequest()
                .getHeaders()
                .getFirst(HttpHeaders.AUTHORIZATION);

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return deny(exchange);
        }

        String token = authHeader.substring(7);

        // Validate token
        if (!jwtUtil.validateToken(token)) {
            return deny(exchange);
        }

        // ⭐ Extract claims
        String email = jwtUtil.extractEmail(token);
        String userId = jwtUtil.extractUserId(token);
        String role = jwtUtil.extractRole(token);
        System.out.println(role);
        // ⭐ Forward the claims as headers
        ServerWebExchange updatedExchange = exchange.mutate()
                .request(req -> req
                        .headers(headers -> {
                            headers.set("X-User-Id", userId);
                            headers.set("X-Email", email);
                            headers.set("X-Role", role);
                        })
                )
                .build();
        
        //Authorize user and set Reactive Security Context
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
        		userId,
        		null,
        		List.of(new SimpleGrantedAuthority("ROLE_" + role.toUpperCase())));

        return chain.filter(updatedExchange)
        		.contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth));
    }

    private boolean isOpenPath(String path) {
        return OPEN_API_PATHS.stream().anyMatch(path::startsWith);
    }

    private Mono<Void> deny(ServerWebExchange exchange) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        return exchange.getResponse().setComplete();
    }
}

