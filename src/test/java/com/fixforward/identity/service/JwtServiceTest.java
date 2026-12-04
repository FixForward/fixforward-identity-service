package com.fixforward.identity.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import com.fixforward.identity.entity.Role;
import com.fixforward.identity.entity.User;

class JwtServiceTest {

    private JwtEncoder jwtEncoder;
    private JwtService jwtService;
    private User user;

    private final UUID userId =
            UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

    private final String email = "customer@example.com";

    @BeforeEach
    void setUp() {

        jwtEncoder = mock(JwtEncoder.class);
        jwtService = new JwtService(jwtEncoder, 3600L);

        user = mock(User.class);

        Role customerRole = new Role("CUSTOMER");

        when(user.getId()).thenReturn(userId);
        when(user.getEmail()).thenReturn(email);
        when(user.getRole()).thenReturn(customerRole);

        Jwt encodedJwt = mock(Jwt.class);
        when(encodedJwt.getTokenValue()).thenReturn("mock-jwt-token");

        when(jwtEncoder.encode(any(JwtEncoderParameters.class)))
                .thenReturn(encodedJwt);
    }

    @Test
    void generateTokenIncludesUserIdAndExistingClaims() {

        String token = jwtService.generateToken(user);

        assertEquals("mock-jwt-token", token);

        ArgumentCaptor<JwtEncoderParameters> captor =
                ArgumentCaptor.forClass(JwtEncoderParameters.class);

        verify(jwtEncoder).encode(captor.capture());

        JwtEncoderParameters parameters = captor.getValue();
        JwtClaimsSet claims = parameters.getClaims();

        assertEquals(email, claims.getSubject());

        assertEquals(
                userId.toString(),
                claims.getClaimAsString("userId")
        );

        assertEquals(
                List.of("ROLE_CUSTOMER"),
                claims.getClaimAsStringList("roles")
        );

        assertNotNull(claims.getIssuedAt());
        assertNotNull(claims.getExpiresAt());

        assertEquals(
                claims.getIssuedAt().plusSeconds(3600),
                claims.getExpiresAt()
        );

        assertEquals(
                "HS256",
                parameters.getJwsHeader().getAlgorithm().getName()
        );
    }

    @Test
    void constructorRejectsZeroExpiration() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new JwtService(jwtEncoder, 0L)
        );
    }

    @Test
    void constructorRejectsNegativeExpiration() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new JwtService(jwtEncoder, -1L)
        );
    }
}