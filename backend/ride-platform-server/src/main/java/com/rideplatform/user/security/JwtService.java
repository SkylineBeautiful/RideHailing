package com.rideplatform.user.security;

import com.rideplatform.user.config.JwtProperties;
import com.rideplatform.user.dto.CurrentUserResponse;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {

    private final JwtProperties properties;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
    }

    public String createToken(CurrentUserResponse user) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(Duration.ofMinutes(properties.getExpirationMinutes()));

        return Jwts.builder()
                .setSubject(String.valueOf(user.id()))
                .setIssuer("ride-platform")
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(expiresAt))
                .claim("phone", user.phone())
                .claim("displayName", user.displayName())
                .claim("roles", user.roles())
                .signWith(Keys.hmacShaKeyFor(properties.getSecret().getBytes(StandardCharsets.UTF_8)))
                .compact();
    }

    public AuthenticatedUser parse(String token) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(Keys.hmacShaKeyFor(properties.getSecret().getBytes(StandardCharsets.UTF_8)))
                .requireIssuer("ride-platform")
                .build()
                .parseClaimsJws(token)
                .getBody();

        @SuppressWarnings("unchecked")
        java.util.List<String> roles = (java.util.List<String>) claims.get("roles", java.util.List.class);

        return new AuthenticatedUser(
                Long.valueOf(claims.getSubject()),
                claims.get("phone", String.class),
                claims.get("displayName", String.class),
                roles
        );
    }

    public long getExpirationSeconds() {
        return Duration.ofMinutes(properties.getExpirationMinutes()).toSeconds();
    }
}

