package com.clothingstore.clothing_store_be;

import com.clothingstore.clothing_store_be.model.user.User;
import com.clothingstore.clothing_store_be.model.user.UserRole;
import com.clothingstore.clothing_store_be.repository.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.ADMIN_PASSWORD;
import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.MAX_FAILED_ATTEMPTS;
import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.WRONG_PASSWORD;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class AdminLoginLockoutWindowApiIntegrationTests {

    private static final Duration LOCKOUT_WINDOW = Duration.ofMinutes(15);

    @LocalServerPort
    private int port;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtEncoder jwtEncoder;

    @MockitoBean
    private Clock clock;

    private final AtomicReference<Instant> now = new AtomicReference<>();

    private AdminApiTestFixtures fixtures;

    @BeforeEach
    void createFixtures() {
        now.set(Instant.now());
        when(clock.instant()).thenAnswer(invocation -> now.get());
        when(clock.getZone()).thenReturn(ZoneOffset.UTC);
        fixtures = new AdminApiTestFixtures(port, userRepository, jwtEncoder);
    }

    private void advance(Duration duration) {
        now.set(now.get().plus(duration));
    }

    private User lockedOutAdmin() {
        User admin = fixtures.saveUser(fixtures.uniqueEmail(), UserRole.ADMIN, true);
        for (int attempt = 0; attempt < MAX_FAILED_ATTEMPTS; attempt++) {
            assertThat(fixtures.login(admin.email(), WRONG_PASSWORD).status()).isEqualTo(401);
        }
        return admin;
    }

    @Test
    void lockoutReportsTheFullFifteenMinuteWindow() {
        User admin = lockedOutAdmin();

        CartApiTestResponse throttled = fixtures.login(admin.email(), ADMIN_PASSWORD);

        assertThat(throttled.status()).isEqualTo(429);
        assertThat(throttled.header("Retry-After")).isEqualTo(String.valueOf(LOCKOUT_WINDOW.toSeconds()));
        assertThat(throttled.<Integer>read("$.retryAfterSeconds")).isEqualTo((int) LOCKOUT_WINDOW.toSeconds());
    }

    @Test
    void retryAfterCountsDownAndLockoutStillHoldsOneSecondBeforeTheWindowEnds() {
        User admin = lockedOutAdmin();
        advance(LOCKOUT_WINDOW.minusSeconds(1));

        CartApiTestResponse throttled = fixtures.login(admin.email(), ADMIN_PASSWORD);

        assertThat(throttled.status()).isEqualTo(429);
        assertThat(throttled.header("Retry-After")).isEqualTo("1");
    }

    @Test
    void lockoutExpiresWhenTheWindowHasPassed() {
        User admin = lockedOutAdmin();
        advance(LOCKOUT_WINDOW);

        assertThat(fixtures.login(admin.email(), ADMIN_PASSWORD).status()).isEqualTo(200);
    }

    @Test
    void afterTheLockoutExpiresAFreshCountStarts() {
        User admin = lockedOutAdmin();
        advance(LOCKOUT_WINDOW);

        for (int attempt = 0; attempt < MAX_FAILED_ATTEMPTS - 1; attempt++) {
            assertThat(fixtures.login(admin.email(), WRONG_PASSWORD).status()).isEqualTo(401);
        }

        assertThat(fixtures.login(admin.email(), ADMIN_PASSWORD).status()).isEqualTo(200);
    }

    @Test
    void failuresSpreadOverMoreThanTheWindowDoNotAccumulate() {
        User admin = fixtures.saveUser(fixtures.uniqueEmail(), UserRole.ADMIN, true);
        for (int attempt = 0; attempt < MAX_FAILED_ATTEMPTS - 1; attempt++) {
            assertThat(fixtures.login(admin.email(), WRONG_PASSWORD).status()).isEqualTo(401);
        }
        advance(LOCKOUT_WINDOW.plusSeconds(1));

        assertThat(fixtures.login(admin.email(), WRONG_PASSWORD).status()).isEqualTo(401);
        assertThat(fixtures.login(admin.email(), ADMIN_PASSWORD).status()).isEqualTo(200);
    }
}
