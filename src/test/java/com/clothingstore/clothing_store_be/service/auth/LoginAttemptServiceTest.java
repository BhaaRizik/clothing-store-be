package com.clothingstore.clothing_store_be.service.auth;

import com.clothingstore.clothing_store_be.config.LoginThrottleProperties;
import com.clothingstore.clothing_store_be.exception.auth.TooManyLoginAttemptsException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class LoginAttemptServiceTest {

    private static final Instant START = Instant.parse("2026-03-01T10:00:00Z");
    private static final Duration WINDOW = Duration.ofMinutes(15);
    private static final String EMAIL = "admin@example.test";

    @Mock
    private Clock clock;

    private LoginAttemptService loginAttemptService;

    @BeforeEach
    void createService() {
        when(clock.instant()).thenReturn(START);
        loginAttemptService = new LoginAttemptService(new LoginThrottleProperties(3, WINDOW), clock);
    }

    private void failTimes(String email, int failures) {
        IntStream.range(0, failures).forEach(attempt -> loginAttemptService.reserveLoginAttempt(email));
    }

    private void setNow(Instant now) {
        when(clock.instant()).thenReturn(now);
    }

    @Test
    void allowsAttemptsUpToTheFailureLimit() {
        failTimes(EMAIL, 2);

        assertThatCode(() -> loginAttemptService.reserveLoginAttempt(EMAIL)).doesNotThrowAnyException();
    }

    @Test
    void locksOutAfterTheConfiguredNumberOfFailuresWithRetryAfterTheFullWindow() {
        failTimes(EMAIL, 3);

        assertThatThrownBy(() -> loginAttemptService.reserveLoginAttempt(EMAIL))
                .isInstanceOfSatisfying(TooManyLoginAttemptsException.class,
                        exception -> assertThat(exception.getRetryAfterSeconds()).isEqualTo(WINDOW.toSeconds()));
    }

    @Test
    void rejectedAttemptsDoNotExtendTheLockout() {
        failTimes(EMAIL, 3);
        setNow(START.plus(Duration.ofMinutes(5)));
        assertThatThrownBy(() -> loginAttemptService.reserveLoginAttempt(EMAIL))
                .isInstanceOf(TooManyLoginAttemptsException.class);
        setNow(START.plus(WINDOW));

        assertThatCode(() -> loginAttemptService.reserveLoginAttempt(EMAIL)).doesNotThrowAnyException();
    }

    @Test
    void retryAfterCountsDownAndIsNeverZeroWhileLocked() {
        failTimes(EMAIL, 3);
        setNow(START.plus(WINDOW).minusMillis(1));

        assertThatThrownBy(() -> loginAttemptService.reserveLoginAttempt(EMAIL))
                .isInstanceOfSatisfying(TooManyLoginAttemptsException.class,
                        exception -> assertThat(exception.getRetryAfterSeconds()).isEqualTo(1));
    }

    @Test
    void lockoutEndsWhenTheWindowHasPassed() {
        failTimes(EMAIL, 3);
        setNow(START.plus(WINDOW));

        assertThatCode(() -> loginAttemptService.reserveLoginAttempt(EMAIL)).doesNotThrowAnyException();
    }

    @Test
    void failuresOutsideTheWindowStartANewCount() {
        failTimes(EMAIL, 2);
        setNow(START.plus(WINDOW));
        failTimes(EMAIL, 2);

        assertThatCode(() -> loginAttemptService.reserveLoginAttempt(EMAIL)).doesNotThrowAnyException();
        assertThatThrownBy(() -> loginAttemptService.reserveLoginAttempt(EMAIL))
                .isInstanceOf(TooManyLoginAttemptsException.class);
    }

    @Test
    void lockoutLastsAFullWindowFromTheAttemptThatReachedTheLimit() {
        failTimes(EMAIL, 2);
        Instant limitReachedAt = START.plus(Duration.ofMinutes(10));
        setNow(limitReachedAt);
        loginAttemptService.reserveLoginAttempt(EMAIL);
        setNow(limitReachedAt.plus(Duration.ofMinutes(14)));

        assertThatThrownBy(() -> loginAttemptService.reserveLoginAttempt(EMAIL))
                .isInstanceOfSatisfying(TooManyLoginAttemptsException.class,
                        exception -> assertThat(exception.getRetryAfterSeconds()).isEqualTo(60));
    }

    @Test
    void successfulLoginResetsTheFailureCount() {
        failTimes(EMAIL, 2);
        loginAttemptService.resetFailedLogins(EMAIL);
        failTimes(EMAIL, 2);

        assertThatCode(() -> loginAttemptService.reserveLoginAttempt(EMAIL)).doesNotThrowAnyException();
    }

    @Test
    void failuresAreTrackedPerEmail() {
        failTimes(EMAIL, 3);

        assertThatCode(() -> loginAttemptService.reserveLoginAttempt("other@example.test")).doesNotThrowAnyException();
    }

    @Test
    void concurrentReservationsNeverExceedTheLimit() throws Exception {
        int concurrentAttempts = 40;
        CountDownLatch startGate = new CountDownLatch(1);
        AtomicInteger reserved = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        try (ExecutorService executor = Executors.newFixedThreadPool(concurrentAttempts)) {
            List<Future<?>> attempts = IntStream.range(0, concurrentAttempts)
                    .<Future<?>>mapToObj(attempt -> executor.submit(() -> {
                        startGate.await();
                        try {
                            loginAttemptService.reserveLoginAttempt(EMAIL);
                            reserved.incrementAndGet();
                        } catch (TooManyLoginAttemptsException exception) {
                            rejected.incrementAndGet();
                        }
                        return null;
                    }))
                    .toList();
            startGate.countDown();
            for (Future<?> attempt : attempts) {
                attempt.get();
            }
        }

        assertThat(reserved.get()).isEqualTo(3);
        assertThat(rejected.get()).isEqualTo(concurrentAttempts - 3);
    }
}
