package com.clothingstore.clothing_store_be.service.auth;

import com.clothingstore.clothing_store_be.config.JwtProperties;
import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import com.clothingstore.clothing_store_be.model.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminTokenService {

    private final JwtEncoder jwtEncoder;
    private final JwtProperties jwtProperties;
    private final Clock clock;

    public Jwt issueAdminAccessToken(User admin) {
        Instant issuedAt = Instant.now(clock).truncatedTo(ChronoUnit.SECONDS);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(jwtProperties.issuer())
                .subject(admin.id())
                .issuedAt(issuedAt)
                .expiresAt(issuedAt.plus(jwtProperties.accessTokenTtl()))
                .claim(SecurityConstants.EMAIL_CLAIM, admin.email())
                .claim(SecurityConstants.ROLES_CLAIM, List.of(admin.role().name()))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).type(SecurityConstants.JWT_TYPE).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims));
    }
}
