package com.clothingstore.clothing_store_be.config;

import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

@Configuration
@RequiredArgsConstructor
@EnableConfigurationProperties(JwtProperties.class)
public class JwtConfig {

    private final JwtProperties jwtProperties;

    @Bean
    public JwtEncoder jwtEncoder() {
        return NimbusJwtEncoder.withSecretKey(jwtSigningKey())
                .algorithm(MacAlgorithm.HS256)
                .build();
    }

    @Bean
    public JwtDecoder jwtDecoder() {
        NimbusJwtDecoder jwtDecoder = NimbusJwtDecoder.withSecretKey(jwtSigningKey())
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        JwtTimestampValidator expiryRequiredTimestampValidator = new JwtTimestampValidator(jwtProperties.clockSkew());
        expiryRequiredTimestampValidator.setAllowEmptyExpiryClaim(false);
        jwtDecoder.setJwtValidator(JwtValidators.createDefaultWithValidators(expiryRequiredTimestampValidator,
                new JwtIssuerValidator(jwtProperties.issuer())));
        return jwtDecoder;
    }

    private SecretKey jwtSigningKey() {
        return new SecretKeySpec(jwtProperties.secret().getBytes(StandardCharsets.UTF_8),
                SecurityConstants.JWT_SIGNING_KEY_ALGORITHM);
    }
}
