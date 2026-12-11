package com.clothingstore.clothing_store_be.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.validation.BindValidationException;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityPropertiesTest {

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties({JwtProperties.class, LoginThrottleProperties.class})
    static class SecurityPropertiesConfiguration {
    }

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(SecurityPropertiesConfiguration.class);

    @Test
    void bindsJwtAndLoginSettings() {
        contextRunner.withPropertyValues(
                        "app.security.jwt.secret=a-secret-value-that-is-at-least-32-bytes",
                        "app.security.jwt.issuer=clothing-store-be",
                        "app.security.jwt.access-token-ttl=2h",
                        "app.security.jwt.customer-access-token-ttl=24h",
                        "app.security.jwt.clock-skew=60s",
                        "app.security.login.max-failed-attempts=5",
                        "app.security.login.lockout-window=15m")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context.getBean(JwtProperties.class).accessTokenTtl()).isEqualTo(Duration.ofHours(2));
                    assertThat(context.getBean(JwtProperties.class).customerAccessTokenTtl()).isEqualTo(Duration.ofHours(24));
                    assertThat(context.getBean(JwtProperties.class).clockSkew()).isEqualTo(Duration.ofSeconds(60));
                    assertThat(context.getBean(LoginThrottleProperties.class))
                            .isEqualTo(new LoginThrottleProperties(5, Duration.ofMinutes(15)));
                });
    }

    @Test
    void secretShorterThan32BytesFailsStartup() {
        contextRunner.withPropertyValues(
                        "app.security.jwt.secret=too-short-secret",
                        "app.security.jwt.issuer=clothing-store-be",
                        "app.security.jwt.access-token-ttl=2h",
                        "app.security.jwt.clock-skew=60s",
                        "app.security.login.max-failed-attempts=5",
                        "app.security.login.lockout-window=15m")
                .run(context -> assertThat(context).hasFailed().getFailure()
                        .hasRootCauseInstanceOf(BindValidationException.class)
                        .rootCause().hasMessageContaining("secret"));
    }

    @Test
    void missingSecretFailsStartup() {
        contextRunner.withPropertyValues(
                        "app.security.jwt.issuer=clothing-store-be",
                        "app.security.jwt.access-token-ttl=2h",
                        "app.security.jwt.clock-skew=60s")
                .run(context -> assertThat(context).hasFailed().getFailure()
                        .hasRootCauseInstanceOf(BindValidationException.class));
    }

    @Test
    void negativeClockSkewFailsStartup() {
        contextRunner.withPropertyValues(
                        "app.security.jwt.secret=a-secret-value-that-is-at-least-32-bytes",
                        "app.security.jwt.issuer=clothing-store-be",
                        "app.security.jwt.access-token-ttl=2h",
                        "app.security.jwt.clock-skew=-1s")
                .run(context -> assertThat(context).hasFailed().getFailure()
                        .hasRootCauseInstanceOf(BindValidationException.class));
    }

    @Test
    void nonPositiveLoginLimitsFailStartup() {
        contextRunner.withPropertyValues(
                        "app.security.jwt.secret=a-secret-value-that-is-at-least-32-bytes",
                        "app.security.jwt.issuer=clothing-store-be",
                        "app.security.jwt.access-token-ttl=2h",
                        "app.security.jwt.clock-skew=60s",
                        "app.security.login.max-failed-attempts=0",
                        "app.security.login.lockout-window=0s")
                .run(context -> assertThat(context).hasFailed().getFailure()
                        .hasRootCauseInstanceOf(BindValidationException.class));
    }
}
