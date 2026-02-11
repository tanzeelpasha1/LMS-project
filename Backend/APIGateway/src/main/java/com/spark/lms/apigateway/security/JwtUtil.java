package com.spark.lms.apigateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;

@Component
public class JwtUtil {

    private final SecretKey key = Keys.hmacShaKeyFor(
            "MySecretKeyForJWTTokenGenerationNeedsToBeLongEnough".getBytes()
    );

    // Extract all claims
    public Claims extractClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    // Validate token
    public boolean validateToken(String token) {
        try {
            extractClaims(token);
            return true;
        } catch (Exception e) {
            System.out.println("Invalid/Expired Token: " + e.getMessage());
            return false;
        }
    }

    // ⭐ Extract email (subject)
    public String extractEmail(String token) {
        return extractClaims(token).getSubject();
    }

    // ⭐ Extract userId
    public String extractUserId(String token) {
        return extractClaims(token).get("userId", String.class);
    }

    // ⭐ Extract role
    public String extractRole(String token) {
        return extractClaims(token).get("role", String.class);
    }
}
