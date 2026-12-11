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
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AccessTokenService {

    private final JwtEncoder jwtEncoder;
    private final JwtProperties jwtProperties;
    private final Clock clock;

    public Jwt issueAdminAccessToken(User admin) {
        return issueAccessToken(admin, jwtProperties.accessTokenTtl());
    }

    public Jwt issueCustomerAccessToken(User customer) {
        return issueAccessToken(customer, jwtProperties.customerAccessTokenTtl());
    }

    private Jwt issueAccessToken(User user, Duration timeToLive) {
        Instant issuedAt = Instant.now(clock).truncatedTo(ChronoUnit.SECONDS);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(jwtProperties.issuer())
                .subject(user.id())
                .issuedAt(issuedAt)
                .expiresAt(issuedAt.plus(timeToLive))
                .claim(SecurityConstants.EMAIL_CLAIM, user.email())
                .claim(SecurityConstants.ROLES_CLAIM, List.of(user.role().name()))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).type(SecurityConstants.JWT_TYPE).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims));
    }
}
