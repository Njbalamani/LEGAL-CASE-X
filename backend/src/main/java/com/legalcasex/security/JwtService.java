package com.legalcasex.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Service
public class JwtService {

    private final SecretKey key;
    private final long ttlMillis;
    private final String issuer;

    public JwtService(@Value("${legalcasex.jwt.secret}") String secret,
                      @Value("${legalcasex.jwt.access-token-ttl-minutes}") long ttlMinutes,
                      @Value("${legalcasex.jwt.issuer}") String issuer) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.ttlMillis = ttlMinutes * 60_000L;
        this.issuer = issuer;
    }

    public String generateToken(AppUserPrincipal principal) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", principal.getId());
        claims.put("role", principal.getRole().name());
        claims.put("fullName", principal.getFullName());
        if (principal.getClientId() != null) {
            claims.put("clientId", principal.getClientId());
        }
        if (principal.getLawyerId() != null) {
            claims.put("lawyerId", principal.getLawyerId());
        }
        Instant now = Instant.now();
        return Jwts.builder()
                .claims(claims)
                .subject(principal.getUsername())
                .issuer(issuer)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(ttlMillis)))
                .signWith(key)
                .compact();
    }

    public Claims parse(String token) {
        return Jwts.parser().verifyWith(key).requireIssuer(issuer)
                .build().parseSignedClaims(token).getPayload();
    }

    public String extractUsername(String token) {
        return parse(token).getSubject();
    }

    public boolean isValid(String token, AppUserPrincipal principal) {
        try {
            Claims claims = parse(token);
            return claims.getSubject().equalsIgnoreCase(principal.getUsername())
                    && claims.getExpiration().after(new Date())
                    && principal.isEnabled();
        } catch (Exception ex) {
            return false;
        }
    }

    public long getTtlSeconds() {
        return ttlMillis / 1000;
    }
}
