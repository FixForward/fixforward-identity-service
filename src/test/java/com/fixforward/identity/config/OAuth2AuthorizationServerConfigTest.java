package com.fixforward.identity.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;

class OAuth2AuthorizationServerConfigTest {

    private final OAuth2AuthorizationServerConfig configuration = new OAuth2AuthorizationServerConfig();
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Test
    void registersMatchingClientWithOnlyMatchingReadScopeAndShortLivedTokens() {
        var repository = configuration.registeredClientRepository(passwordEncoder,
                "matching-service", "a-long-test-secret", "", "", "", "", "", "");
        RegisteredClient client = repository.findByClientId("matching-service");
        assertTrue(client.getAuthorizationGrantTypes().contains(AuthorizationGrantType.CLIENT_CREDENTIALS));
        assertTrue(client.getClientAuthenticationMethods().contains(ClientAuthenticationMethod.CLIENT_SECRET_BASIC));
        assertEquals(java.util.Set.of("matching.read"), client.getScopes());
        assertEquals(Duration.ofMinutes(5), client.getTokenSettings().getAccessTokenTimeToLive());
        assertTrue(passwordEncoder.matches("a-long-test-secret", client.getClientSecret()));
    }

    @Test
    void registersDedicatedQuotationClientWithOnlyMatchingReadScope() {
        var repository = configuration.registeredClientRepository(passwordEncoder,
                "matching-service", "matching-secret", "quotation-service", "quotation-secret",
                "", "", "", "");
        RegisteredClient client = repository.findByClientId("quotation-service");
        assertTrue(client.getAuthorizationGrantTypes().contains(AuthorizationGrantType.CLIENT_CREDENTIALS));
        assertEquals(java.util.Set.of("matching.read"), client.getScopes());
        assertTrue(passwordEncoder.matches("quotation-secret", client.getClientSecret()));
    }

    @Test
    void registersBookingClientWithOnlyAcceptedQuotationReadScope() {
        var repository = configuration.registeredClientRepository(passwordEncoder,
                "matching-service", "matching-secret", "", "", "booking-service", "booking-secret",
                "", "");
        RegisteredClient client = repository.findByClientId("booking-service");
        assertTrue(client.getAuthorizationGrantTypes().contains(AuthorizationGrantType.CLIENT_CREDENTIALS));
        assertTrue(client.getClientAuthenticationMethods().contains(ClientAuthenticationMethod.CLIENT_SECRET_BASIC));
        assertEquals(java.util.Set.of("quotation.accepted.read"), client.getScopes());
        assertEquals(Duration.ofMinutes(5), client.getTokenSettings().getAccessTokenTimeToLive());
        assertTrue(passwordEncoder.matches("booking-secret", client.getClientSecret()));
    }

    @Test
    void rejectsPartiallyConfiguredQuotationCredentials() {
        assertThrows(IllegalStateException.class, () -> configuration.registeredClientRepository(
                passwordEncoder, "matching-service", "matching-secret", "quotation-service", "",
                "", "", "", ""));
    }

    @Test
    void rejectsPartiallyConfiguredBookingCredentials() {
        assertThrows(IllegalStateException.class, () -> configuration.registeredClientRepository(
                passwordEncoder, "matching-service", "matching-secret", "", "", "booking-service", "",
                "", ""));
    }

    @Test
    void rejectsMissingMatchingClientCredentials() {
        assertThrows(IllegalStateException.class, () -> configuration.registeredClientRepository(
                passwordEncoder, "matching-service", " ", "", "", "", "", "", ""));
    }

    @Test
    void registersLifecycleClientWithOnlyLifecycleExplanationScope() {
        var repository = configuration.registeredClientRepository(passwordEncoder,
                "matching-service", "matching-secret", "", "", "", "",
                "lifecycle-service", "lifecycle-secret");
        RegisteredClient client = repository.findByClientId("lifecycle-service");
        assertEquals(java.util.Set.of("lifecycle.explanation.write"), client.getScopes());
        assertEquals(Duration.ofMinutes(5), client.getTokenSettings().getAccessTokenTimeToLive());
        assertTrue(passwordEncoder.matches("lifecycle-secret", client.getClientSecret()));
    }

    @Test
    void rejectsPartiallyConfiguredLifecycleCredentials() {
        assertThrows(IllegalStateException.class, () -> configuration.registeredClientRepository(
                passwordEncoder, "matching-service", "matching-secret", "", "", "", "",
                "lifecycle-service", ""));
    }
}