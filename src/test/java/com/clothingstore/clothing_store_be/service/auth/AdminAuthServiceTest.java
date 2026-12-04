package com.clothingstore.clothing_store_be.service.auth;

import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import com.clothingstore.clothing_store_be.dto.auth.AdminLoginRequest;
import com.clothingstore.clothing_store_be.dto.auth.AdminLoginResponse;
import com.clothingstore.clothing_store_be.exception.auth.InvalidCredentialsException;
import com.clothingstore.clothing_store_be.exception.auth.TooManyLoginAttemptsException;
import com.clothingstore.clothing_store_be.mapper.auth.AdminTokenMapperImpl;
import com.clothingstore.clothing_store_be.model.user.User;
import com.clothingstore.clothing_store_be.model.user.UserRole;
import com.clothingstore.clothing_store_be.repository.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminAuthServiceTest {

    private static final String EMAIL = "admin@example.test";
    private static final String PASSWORD = "correct-password";
    private static final String HASH = "$2y$12$storedhash";
    private static final Instant EXPIRES_AT = Instant.parse("2026-03-01T12:00:00Z");

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private LoginAttemptService loginAttemptService;

    @Mock
    private AdminTokenService adminTokenService;

    private AdminAuthService adminAuthService;

    @BeforeEach
    void createService() {
        adminAuthService = new AdminAuthService(userRepository, passwordEncoder, loginAttemptService, adminTokenService,
                new AdminTokenMapperImpl());
    }

    private static User user(UserRole role, boolean active) {
        return new User("650000000000000000000001", EMAIL, HASH, role, active, Instant.EPOCH, Instant.EPOCH);
    }

    private static Jwt token() {
        return Jwt.withTokenValue("header.payload.signature").header("alg", "HS256").subject("650000000000000000000001")
                .claim("roles", List.of("ADMIN")).issuedAt(EXPIRES_AT.minusSeconds(7200)).expiresAt(EXPIRES_AT).build();
    }

    @Test
    void activeAdminWithCorrectPasswordGetsABearerToken() {
        User admin = user(UserRole.ADMIN, true);
        when(userRepository.findByEmailAndActiveTrueAndRole(EMAIL, UserRole.ADMIN)).thenReturn(Optional.of(admin));
        when(passwordEncoder.matches(PASSWORD, HASH)).thenReturn(true);
        when(adminTokenService.issueAdminAccessToken(admin)).thenReturn(token());

        AdminLoginResponse response = adminAuthService.loginAdmin(new AdminLoginRequest(EMAIL, PASSWORD));

        assertThat(response).isEqualTo(new AdminLoginResponse("header.payload.signature", "Bearer", EXPIRES_AT));
        verify(loginAttemptService).reserveLoginAttempt(EMAIL);
        verify(loginAttemptService).resetFailedLogins(EMAIL);
    }

    @Test
    void emailIsLowercasedBeforeLookupAndThrottling() {
        User admin = user(UserRole.ADMIN, true);
        when(userRepository.findByEmailAndActiveTrueAndRole(EMAIL, UserRole.ADMIN)).thenReturn(Optional.of(admin));
        when(passwordEncoder.matches(PASSWORD, HASH)).thenReturn(true);
        when(adminTokenService.issueAdminAccessToken(admin)).thenReturn(token());

        adminAuthService.loginAdmin(new AdminLoginRequest("Admin@Example.TEST", PASSWORD));

        verify(loginAttemptService).reserveLoginAttempt(EMAIL);
        verify(userRepository).findByEmailAndActiveTrueAndRole(EMAIL, UserRole.ADMIN);
    }

    @Test
    void unknownEmailStillRunsThePasswordEncoderAgainstTheDummyHash() {
        when(userRepository.findByEmailAndActiveTrueAndRole(EMAIL, UserRole.ADMIN)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminAuthService.loginAdmin(new AdminLoginRequest(EMAIL, PASSWORD)))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(passwordEncoder).matches(PASSWORD, SecurityConstants.DUMMY_PASSWORD_HASH);
        verify(loginAttemptService).reserveLoginAttempt(EMAIL);
        verify(loginAttemptService, never()).resetFailedLogins(anyString());
        verifyNoInteractions(adminTokenService);
    }

    @Test
    void wrongPasswordIsRejectedAndRecorded() {
        when(userRepository.findByEmailAndActiveTrueAndRole(EMAIL, UserRole.ADMIN)).thenReturn(Optional.of(user(UserRole.ADMIN, true)));
        when(passwordEncoder.matches(PASSWORD, HASH)).thenReturn(false);

        assertThatThrownBy(() -> adminAuthService.loginAdmin(new AdminLoginRequest(EMAIL, PASSWORD)))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(loginAttemptService).reserveLoginAttempt(EMAIL);
        verify(loginAttemptService, never()).resetFailedLogins(anyString());
        verifyNoInteractions(adminTokenService);
    }

    @Test
    void inactiveAdminIsNotFoundByTheQueryAndIsCheckedAgainstTheDummyHash() {
        when(userRepository.findByEmailAndActiveTrueAndRole(EMAIL, UserRole.ADMIN)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminAuthService.loginAdmin(new AdminLoginRequest(EMAIL, PASSWORD)))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(passwordEncoder).matches(PASSWORD, SecurityConstants.DUMMY_PASSWORD_HASH);
        verify(loginAttemptService).reserveLoginAttempt(EMAIL);
        verify(loginAttemptService, never()).resetFailedLogins(anyString());
        verifyNoInteractions(adminTokenService);
    }

    @Test
    void customerIsNotFoundByTheQueryAndGetsTheSameErrorAfterTheDummyHashCheck() {
        when(userRepository.findByEmailAndActiveTrueAndRole(EMAIL, UserRole.ADMIN)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminAuthService.loginAdmin(new AdminLoginRequest(EMAIL, PASSWORD)))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("The email or password is incorrect.");

        verify(passwordEncoder).matches(PASSWORD, SecurityConstants.DUMMY_PASSWORD_HASH);
        verify(loginAttemptService).reserveLoginAttempt(EMAIL);
        verify(loginAttemptService, never()).resetFailedLogins(anyString());
        verifyNoInteractions(adminTokenService);
    }

    @Test
    void lockedOutEmailIsRejectedBeforeAnyLookupEvenWithTheCorrectPassword() {
        doThrow(new TooManyLoginAttemptsException(120)).when(loginAttemptService).reserveLoginAttempt(EMAIL);

        assertThatThrownBy(() -> adminAuthService.loginAdmin(new AdminLoginRequest(EMAIL, PASSWORD)))
                .isInstanceOf(TooManyLoginAttemptsException.class);

        verifyNoInteractions(userRepository, passwordEncoder, adminTokenService);
        verify(loginAttemptService, never()).resetFailedLogins(any());
    }
}
