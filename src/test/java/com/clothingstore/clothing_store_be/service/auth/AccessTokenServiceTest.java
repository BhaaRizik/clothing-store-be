package com.clothingstore.clothing_store_be.service.auth;

import com.clothingstore.clothing_store_be.config.JwtConfig;
import com.clothingstore.clothing_store_be.config.JwtProperties;
import com.clothingstore.clothing_store_be.model.user.User;
import com.clothingstore.clothing_store_be.model.user.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class AccessTokenServiceTest {

    private static final JwtProperties JWT_PROPERTIES = new JwtProperties(
            "unit-test-secret-that-is-at-least-32-bytes", "clothing-store-test", Duration.ofHours(2), Duration.ofHours(24), Duration.ofSeconds(60));
    private static final User ADMIN = new User("650000000000000000000001", "admin@example.test", null, null, "$2y$12$hash",
            UserRole.ADMIN, true, Instant.EPOCH, Instant.EPOCH);

    private final JwtConfig jwtConfig = new JwtConfig(JWT_PROPERTIES);

    private AccessTokenService accessTokenService(Clock clock) {
        return new AccessTokenService(jwtConfig.jwtEncoder(), JWT_PROPERTIES, clock);
    }

    @Test
    void issuesAnHs256TokenWithTheAgreedClaims() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Jwt issued = accessTokenService(Clock.fixed(now, ZoneOffset.UTC)).issueAdminAccessToken(ADMIN);

        String joseHeader = new String(Base64.getUrlDecoder().decode(issued.getTokenValue().split("\\.")[0]),
                StandardCharsets.UTF_8);
        assertThat(joseHeader).contains("\"alg\":\"HS256\"").contains("\"typ\":\"JWT\"");
        assertThat(issued.getSubject()).isEqualTo(ADMIN.id());
        assertThat(issued.getClaimAsString("email")).isEqualTo("admin@example.test");
        assertThat(issued.getClaimAsStringList("roles")).containsExactly("ADMIN");
        assertThat(issued.getClaimAsString("iss")).isEqualTo("clothing-store-test");
        assertThat(issued.getIssuedAt()).isEqualTo(now);
        assertThat(issued.getExpiresAt()).isEqualTo(now.plus(Duration.ofHours(2)));
        assertThat(issued.getClaims()).doesNotContainKeys("passwordHash", "password");
    }

    @Test
    void issuedTokenIsAcceptedByTheConfiguredDecoder() {
        Jwt issued = accessTokenService(Clock.systemUTC()).issueAdminAccessToken(ADMIN);
        JwtDecoder jwtDecoder = jwtConfig.jwtDecoder();

        Jwt decoded = jwtDecoder.decode(issued.getTokenValue());

        assertThat(decoded.getSubject()).isEqualTo(ADMIN.id());
        assertThat(decoded.getClaimAsStringList("roles")).containsExactly("ADMIN");
    }

    @Test
    void tokenPayloadDoesNotContainThePasswordHash() {
        Jwt issued = accessTokenService(Clock.systemUTC()).issueAdminAccessToken(ADMIN);
        String payload = new String(Base64.getUrlDecoder().decode(issued.getTokenValue().split("\\.")[1]),
                StandardCharsets.UTF_8);

        assertThat(payload).doesNotContain("$2y$").doesNotContain("passwordHash");
    }

    @Test
    void customerTokensUseTheCustomerLifetimeAndTheCustomerRole() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        User customer = new User("650000000000000000000002", "dana@example.com", "Dana Levi", null, "$2a$10$hash",
                UserRole.CUSTOMER, true, Instant.EPOCH, Instant.EPOCH);

        Jwt issued = accessTokenService(Clock.fixed(now, ZoneOffset.UTC)).issueCustomerAccessToken(customer);

        assertThat(issued.getSubject()).isEqualTo(customer.id());
        assertThat(issued.getClaimAsStringList("roles")).containsExactly("CUSTOMER");
        assertThat(issued.getExpiresAt()).isEqualTo(now.plus(Duration.ofHours(24)));
        assertThat(jwtConfig.jwtDecoder().decode(issued.getTokenValue()).getSubject()).isEqualTo(customer.id());
    }
}
