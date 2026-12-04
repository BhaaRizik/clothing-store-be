package com.clothingstore.clothing_store_be.mapper.auth;

import com.clothingstore.clothing_store_be.dto.auth.AdminLoginResponse;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class AdminTokenMapperTest {

    private final AdminTokenMapper adminTokenMapper = new AdminTokenMapperImpl();

    @Test
    void mapsTokenValueExpiryAndBearerType() {
        Instant expiresAt = Instant.parse("2026-03-01T12:00:00Z");
        Jwt accessToken = Jwt.withTokenValue("a.b.c").header("alg", "HS256").subject("user")
                .issuedAt(expiresAt.minusSeconds(60)).expiresAt(expiresAt).build();

        assertThat(adminTokenMapper.toAdminLoginResponse(accessToken))
                .isEqualTo(new AdminLoginResponse("a.b.c", "Bearer", expiresAt));
    }
}
