package com.eventhub.service;

import com.eventhub.model.Role;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.util.Date;

public class JwtService {

    private final SecretKey signingKey;
    private final long expiration;

    public JwtService(
            String secret,
            long expiration
    ) {
        this.signingKey = Keys.hmacShaKeyFor(
                Decoders.BASE64.decode(secret)
        );

        this.expiration = expiration;
    }

    // Generate JWT token
    public String generateToken(
            String email,
            Role role
    ) {

        Date issuedAt = new Date();

        Date expirationDate = new Date(
                issuedAt.getTime() + expiration
        );

        return Jwts.builder()
                .subject(email)
                .claim("role", role.name())
                .issuedAt(issuedAt)
                .expiration(expirationDate)
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    // Extract email from JWT
    public String extractEmail(String token) {

        return extractAllClaims(token)
                .getSubject();
    }

    // Extract role from JWT
    public Role extractRole(String token) {

        String role = extractAllClaims(token)
                .get("role", String.class);

        return Role.valueOf(role);
    }

    // Validate JWT token
    public boolean isTokenValid(String token) {

        try {

            Claims claims = extractAllClaims(token);

            return claims.getExpiration() != null
                    && claims.getExpiration().after(new Date())
                    && claims.getSubject() != null
                    && !claims.getSubject().isBlank()
                    && extractRoleFromClaims(claims) != null;

        } catch (JwtException | IllegalArgumentException e) {

            return false;
        }
    }

    // Extract and validate signed claims
    private Claims extractAllClaims(String token) {

        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private Role extractRoleFromClaims(Claims claims) {

        String role = claims.get("role", String.class);

        if (role == null) {
            return null;
        }

        return Role.valueOf(role);
    }
}