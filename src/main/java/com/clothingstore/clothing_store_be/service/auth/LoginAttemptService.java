package com.clothingstore.clothing_store_be.service.auth;

import com.clothingstore.clothing_store_be.config.LoginThrottleProperties;
import com.clothingstore.clothing_store_be.exception.auth.TooManyLoginAttemptsException;
import com.clothingstore.clothing_store_be.model.auth.FailedLoginAttempts;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class LoginAttemptService {

    private final LoginThrottleProperties loginThrottleProperties;
    private final Clock clock;
    private final Map<String, FailedLoginAttempts> failedAttemptsByEmail = new ConcurrentHashMap<>();

    public void reserveLoginAttempt(String normalizedEmail) {
        Instant now = Instant.now(clock);
        removeExpiredFailedAttempts(now);
        failedAttemptsByEmail.compute(normalizedEmail, (email, existingAttempts) -> reserveAttempt(
                Optional.ofNullable(existingAttempts).filter(failedAttempts -> isActive(failedAttempts, now)), now));
    }

    public void resetFailedLogins(String normalizedEmail) {
        failedAttemptsByEmail.remove(normalizedEmail);
    }

    private FailedLoginAttempts reserveAttempt(Optional<FailedLoginAttempts> activeAttempts, Instant now) {
        activeAttempts
                .filter(failedAttempts -> failedAttempts.failureCount() >= loginThrottleProperties.maxFailedAttempts())
                .ifPresent(failedAttempts -> {
                    throw new TooManyLoginAttemptsException(secondsUntil(failedAttempts.expiresAt(), now));
                });
        int failureCount = activeAttempts.map(FailedLoginAttempts::failureCount).orElse(0) + 1;
        Instant windowEnd = now.plus(loginThrottleProperties.lockoutWindow());
        Instant expiresAt = failureCount >= loginThrottleProperties.maxFailedAttempts()
                ? windowEnd
                : activeAttempts.map(FailedLoginAttempts::expiresAt).orElse(windowEnd);
        return new FailedLoginAttempts(failureCount, expiresAt);
    }

    private void removeExpiredFailedAttempts(Instant now) {
        failedAttemptsByEmail.values().removeIf(failedAttempts -> !isActive(failedAttempts, now));
    }

    private static boolean isActive(FailedLoginAttempts failedAttempts, Instant now) {
        return now.isBefore(failedAttempts.expiresAt());
    }

    private static long secondsUntil(Instant expiresAt, Instant now) {
        Duration remaining = Duration.between(now, expiresAt);
        long wholeSeconds = remaining.toSeconds();
        return remaining.toNanosPart() > 0 || wholeSeconds == 0 ? wholeSeconds + 1 : wholeSeconds;
    }
}
