package com.clothingstore.clothing_store_be.service.auth;

import com.clothingstore.clothing_store_be.dto.auth.CustomerAuthResponse;
import com.clothingstore.clothing_store_be.dto.auth.CustomerLoginRequest;
import com.clothingstore.clothing_store_be.dto.auth.CustomerRegistrationRequest;
import com.clothingstore.clothing_store_be.exception.auth.EmailAlreadyRegisteredException;
import com.clothingstore.clothing_store_be.exception.auth.InvalidCredentialsException;
import com.clothingstore.clothing_store_be.exception.auth.TooManyLoginAttemptsException;
import com.clothingstore.clothing_store_be.mapper.auth.CustomerTokenMapperImpl;
import com.clothingstore.clothing_store_be.mapper.user.UserMapperImpl;
import com.clothingstore.clothing_store_be.model.auth.DummyPasswordHash;
import com.clothingstore.clothing_store_be.model.user.User;
import com.clothingstore.clothing_store_be.model.user.UserRole;
import com.clothingstore.clothing_store_be.repository.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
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
class CustomerAuthServiceTest {

    private static final String CUSTOMER_ID = "650000000000000000000002";
    private static final String EMAIL = "dana@example.com";
    private static final String LOGIN_ATTEMPT_KEY = "customer:" + EMAIL;
    private static final DummyPasswordHash DUMMY_PASSWORD_HASH =
            new DummyPasswordHash("{pbkdf2@SpringSecurity_v5_8}startup-generated-dummy-hash");
    private static final String PASSWORD = "correct-password";
    private static final String HASH = "$2a$10$storedhash";
    private static final Instant NOW = Instant.parse("2026-12-11T10:00:00Z");
    private static final Instant EXPIRES_AT = NOW.plusSeconds(86400);

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private LoginAttemptService loginAttemptService;

    @Mock
    private AccessTokenService accessTokenService;

    private CustomerAuthService customerAuthService;

    @BeforeEach
    void createService() {
        customerAuthService = new CustomerAuthService(userRepository, passwordEncoder, DUMMY_PASSWORD_HASH,
                loginAttemptService, accessTokenService, new UserMapperImpl(), new CustomerTokenMapperImpl(),
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static User customer(boolean active) {
        return new User(CUSTOMER_ID, EMAIL, "Dana Levi", null, HASH, UserRole.CUSTOMER, active, NOW, NOW);
    }

    private static Jwt token() {
        return Jwt.withTokenValue("header.payload.signature").header("alg", "HS256").subject(CUSTOMER_ID)
                .claim("roles", List.of("CUSTOMER")).issuedAt(NOW).expiresAt(EXPIRES_AT).build();
    }

    private static CustomerRegistrationRequest registration(String email) {
        return new CustomerRegistrationRequest("Dana Levi", email, PASSWORD, "0501234567");
    }

    @Test
    void registrationStoresAnActiveCustomerWithANormalizedEmailAndHashedPasswordAndSignsIn() {
        when(userRepository.existsByEmail(EMAIL)).thenReturn(false);
        when(passwordEncoder.encode(PASSWORD)).thenReturn(HASH);
        when(userRepository.insert(any(User.class))).thenAnswer(invocation -> {
            User toInsert = invocation.getArgument(0);
            return new User(CUSTOMER_ID, toInsert.email(), toInsert.fullName(), toInsert.phone(), toInsert.passwordHash(),
                    toInsert.role(), toInsert.active(), toInsert.createdAt(), toInsert.updatedAt());
        });
        when(accessTokenService.issueCustomerAccessToken(any(User.class))).thenReturn(token());

        CustomerAuthResponse response = customerAuthService.registerCustomer(registration("  Dana@Example.COM "));

        assertThat(response).isEqualTo(new CustomerAuthResponse("header.payload.signature", "Bearer", EXPIRES_AT));
        ArgumentCaptor<User> inserted = ArgumentCaptor.forClass(User.class);
        verify(userRepository).insert(inserted.capture());
        assertThat(inserted.getValue()).isEqualTo(
                new User(null, EMAIL, "Dana Levi", "0501234567", HASH, UserRole.CUSTOMER, true, NOW, NOW));
        ArgumentCaptor<User> tokenOwner = ArgumentCaptor.forClass(User.class);
        verify(accessTokenService).issueCustomerAccessToken(tokenOwner.capture());
        assertThat(tokenOwner.getValue().id()).isEqualTo(CUSTOMER_ID);
    }

    @Test
    void registrationWithAnExistingEmailIsRejectedBeforeHashing() {
        when(userRepository.existsByEmail(EMAIL)).thenReturn(true);

        assertThatThrownBy(() -> customerAuthService.registerCustomer(registration("DANA@example.com")))
                .isInstanceOf(EmailAlreadyRegisteredException.class);

        verify(userRepository, never()).insert(any(User.class));
        verifyNoInteractions(passwordEncoder, accessTokenService);
    }

    @Test
    void concurrentRegistrationLosingTheUniqueIndexRaceIsRejectedAsDuplicate() {
        when(userRepository.existsByEmail(EMAIL)).thenReturn(false);
        when(passwordEncoder.encode(PASSWORD)).thenReturn(HASH);
        when(userRepository.insert(any(User.class))).thenThrow(new DuplicateKeyException("uk_users_email"));

        assertThatThrownBy(() -> customerAuthService.registerCustomer(registration(EMAIL)))
                .isInstanceOf(EmailAlreadyRegisteredException.class);

        verifyNoInteractions(accessTokenService);
    }

    @Test
    void activeCustomerWithCorrectPasswordGetsACustomerToken() {
        User customer = customer(true);
        when(userRepository.findByEmailAndActiveTrueAndRole(EMAIL, UserRole.CUSTOMER)).thenReturn(Optional.of(customer));
        when(passwordEncoder.matches(PASSWORD, HASH)).thenReturn(true);
        when(accessTokenService.issueCustomerAccessToken(customer)).thenReturn(token());

        CustomerAuthResponse response = customerAuthService.loginCustomer(new CustomerLoginRequest("Dana@Example.com", PASSWORD));

        assertThat(response).isEqualTo(new CustomerAuthResponse("header.payload.signature", "Bearer", EXPIRES_AT));
        verify(loginAttemptService).reserveLoginAttempt(LOGIN_ATTEMPT_KEY);
        verify(loginAttemptService).resetFailedLogins(LOGIN_ATTEMPT_KEY);
    }

    @Test
    void unknownEmailOrNonCustomerStillRunsThePasswordEncoderAgainstTheDummyHash() {
        when(userRepository.findByEmailAndActiveTrueAndRole(EMAIL, UserRole.CUSTOMER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerAuthService.loginCustomer(new CustomerLoginRequest(EMAIL, PASSWORD)))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(passwordEncoder).matches(PASSWORD, DUMMY_PASSWORD_HASH.passwordHash());
        verify(loginAttemptService, never()).resetFailedLogins(anyString());
        verifyNoInteractions(accessTokenService);
    }

    @Test
    void wrongPasswordGetsTheSameError() {
        when(userRepository.findByEmailAndActiveTrueAndRole(EMAIL, UserRole.CUSTOMER))
                .thenReturn(Optional.of(customer(true)));
        when(passwordEncoder.matches("wrong-password", HASH)).thenReturn(false);

        assertThatThrownBy(() -> customerAuthService.loginCustomer(new CustomerLoginRequest(EMAIL, "wrong-password")))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(loginAttemptService, never()).resetFailedLogins(anyString());
        verifyNoInteractions(accessTokenService);
    }

    @Test
    void throttledLoginNeverReachesTheRepository() {
        doThrow(new TooManyLoginAttemptsException(60)).when(loginAttemptService).reserveLoginAttempt(LOGIN_ATTEMPT_KEY);

        assertThatThrownBy(() -> customerAuthService.loginCustomer(new CustomerLoginRequest(EMAIL, PASSWORD)))
                .isInstanceOf(TooManyLoginAttemptsException.class);

        verifyNoInteractions(userRepository, passwordEncoder, accessTokenService);
    }
}
