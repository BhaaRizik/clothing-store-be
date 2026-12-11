package com.clothingstore.clothing_store_be.service.auth;

import com.clothingstore.clothing_store_be.constants.LogMessages;
import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import com.clothingstore.clothing_store_be.dto.auth.AdminLoginRequest;
import com.clothingstore.clothing_store_be.dto.auth.AdminLoginResponse;
import com.clothingstore.clothing_store_be.exception.auth.InvalidCredentialsException;
import com.clothingstore.clothing_store_be.exception.auth.TooManyLoginAttemptsException;
import com.clothingstore.clothing_store_be.mapper.auth.AdminTokenMapper;
import com.clothingstore.clothing_store_be.model.auth.DummyPasswordHash;
import com.clothingstore.clothing_store_be.model.user.User;
import com.clothingstore.clothing_store_be.model.user.UserRole;
import com.clothingstore.clothing_store_be.repository.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminAuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final DummyPasswordHash dummyPasswordHash;
    private final LoginAttemptService loginAttemptService;
    private final AccessTokenService accessTokenService;
    private final AdminTokenMapper adminTokenMapper;

    public AdminLoginResponse loginAdmin(AdminLoginRequest loginRequest) {
        String normalizedEmail = normalizeEmail(loginRequest.email());
        String loginAttemptKey = SecurityConstants.ADMIN_LOGIN_ATTEMPT_PREFIX + normalizedEmail;
        reserveLoginAttempt(loginAttemptKey);
        Optional<User> activeAdmin = userRepository.findByEmailAndActiveTrueAndRole(normalizedEmail, UserRole.ADMIN);
        String passwordHash = activeAdmin.map(User::passwordHash).orElse(dummyPasswordHash.passwordHash());
        boolean passwordMatches = passwordEncoder.matches(loginRequest.password(), passwordHash);
        Optional<User> authenticatedAdmin = activeAdmin.filter(candidate -> passwordMatches);
        if (authenticatedAdmin.isEmpty()) {
            log.warn(LogMessages.ADMIN_LOGIN_FAILED);
            throw new InvalidCredentialsException();
        }
        loginAttemptService.resetFailedLogins(loginAttemptKey);
        log.info(LogMessages.ADMIN_LOGIN_SUCCEEDED);
        return adminTokenMapper.toAdminLoginResponse(accessTokenService.issueAdminAccessToken(authenticatedAdmin.get()));
    }

    private void reserveLoginAttempt(String loginAttemptKey) {
        try {
            loginAttemptService.reserveLoginAttempt(loginAttemptKey);
        } catch (TooManyLoginAttemptsException exception) {
            log.warn(LogMessages.ADMIN_LOGIN_THROTTLED);
            throw exception;
        }
    }

    private static String normalizeEmail(String email) {
        return Optional.ofNullable(email)
                .map(String::strip)
                .map(value -> value.toLowerCase(Locale.ROOT))
                .orElseGet(String::new);
    }
}
