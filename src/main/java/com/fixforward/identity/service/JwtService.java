package com.fixforward.identity.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;

import com.fixforward.identity.entity.User;

@Service
public class JwtService {

    private final JwtEncoder jwtEncoder;
    private final long expirationSeconds;
    private final String issuer;
    private final String audience;
    private final boolean legacyTestMode;

    public JwtService(JwtEncoder jwtEncoder, long expirationSeconds) {
        this.jwtEncoder = jwtEncoder;
        this.expirationSeconds = expirationSeconds;
        this.issuer = "http://localhost:8080";
        this.audience = "fixforward-api";
        this.legacyTestMode = true;
        if (expirationSeconds <= 0) throw new IllegalArgumentException("JWT expiration must be greater than zero");
    }

    @Autowired
    public JwtService(
            JwtEncoder jwtEncoder,
            @Value("${fixforward.jwt.expiration-seconds:3600}")
            long expirationSeconds,
            @Value("${fixforward.jwt.issuer:http://localhost:8080}") String issuer,
            @Value("${fixforward.jwt.audience:fixforward-api}") String audience) {

        this.jwtEncoder = jwtEncoder;
        this.expirationSeconds = expirationSeconds;
        this.issuer = issuer;
        this.audience = audience;
        this.legacyTestMode = false;

        if (expirationSeconds <= 0) {
            throw new IllegalArgumentException(
                "JWT expiration must be greater than zero");
}
    }

    public String generateToken(User user) {

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(user.getEmail())
                .issuer(issuer)
                .audience(List.of(audience))
                .issuedAt(now)
                .expiresAt(now.plus(expirationSeconds, ChronoUnit.SECONDS))
                .claim("roles", List.of(
                        "ROLE_" + user.getRole().getName()))
                .claim("userId", user.getId().toString())
                .build();

        JwsHeader header = legacyTestMode
                ? JwsHeader.with(MacAlgorithm.HS256).build()
                : JwsHeader.with(SignatureAlgorithm.RS256).build();

        return jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims))
                .getTokenValue();
    }

    public long getExpirationSeconds() {
        return expirationSeconds;
    }

    public String generateClientToken(String clientId, String scope) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(clientId).issuer(issuer).audience(List.of(audience))
                .issuedAt(now).expiresAt(now.plus(expirationSeconds, ChronoUnit.SECONDS))
                .claim("client_id", clientId).claim("scope", scope).claim("roles", List.of("ROLE_SERVICE"))
                .build();
        return jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(SignatureAlgorithm.RS256).build(), claims)).getTokenValue();
    }
}
