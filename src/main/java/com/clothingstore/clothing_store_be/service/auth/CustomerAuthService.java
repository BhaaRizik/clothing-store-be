package com.clothingstore.clothing_store_be.service.auth;

import com.clothingstore.clothing_store_be.constants.LogMessages;
import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import com.clothingstore.clothing_store_be.dto.auth.CustomerAuthResponse;
import com.clothingstore.clothing_store_be.dto.auth.CustomerLoginRequest;
import com.clothingstore.clothing_store_be.dto.auth.CustomerRegistrationRequest;
import com.clothingstore.clothing_store_be.exception.auth.EmailAlreadyRegisteredException;
import com.clothingstore.clothing_store_be.exception.auth.InvalidCredentialsException;
import com.clothingstore.clothing_store_be.exception.auth.TooManyLoginAttemptsException;
import com.clothingstore.clothing_store_be.mapper.auth.CustomerTokenMapper;
import com.clothingstore.clothing_store_be.mapper.user.UserMapper;
import com.clothingstore.clothing_store_be.model.auth.DummyPasswordHash;
import com.clothingstore.clothing_store_be.model.user.User;
import com.clothingstore.clothing_store_be.model.user.UserRole;
import com.clothingstore.clothing_store_be.repository.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.Locale;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerAuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final DummyPasswordHash dummyPasswordHash;
    private final LoginAttemptService loginAttemptService;
    private final AccessTokenService accessTokenService;
    private final UserMapper userMapper;
    private final CustomerTokenMapper customerTokenMapper;
    private final Clock clock;

    public CustomerAuthResponse registerCustomer(CustomerRegistrationRequest registrationRequest) {
        String normalizedEmail = normalizeEmail(registrationRequest.email());
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw rejectDuplicateRegistration();
        }
        User newCustomer = userMapper.toNewCustomer(registrationRequest, normalizedEmail,
                passwordEncoder.encode(registrationRequest.password()), clock.instant());
        User registeredCustomer = insertNewCustomer(newCustomer);
        log.info(LogMessages.CUSTOMER_REGISTERED);
        return customerTokenMapper.toCustomerAuthResponse(accessTokenService.issueCustomerAccessToken(registeredCustomer));
    }

    public CustomerAuthResponse loginCustomer(CustomerLoginRequest loginRequest) {
        String normalizedEmail = normalizeEmail(loginRequest.email());
        String loginAttemptKey = SecurityConstants.CUSTOMER_LOGIN_ATTEMPT_PREFIX + normalizedEmail;
        reserveLoginAttempt(loginAttemptKey);
        Optional<User> activeCustomer =
                userRepository.findByEmailAndActiveTrueAndRole(normalizedEmail, UserRole.CUSTOMER);
        String passwordHash = activeCustomer.map(User::passwordHash).orElse(dummyPasswordHash.passwordHash());
        boolean passwordMatches = passwordEncoder.matches(loginRequest.password(), passwordHash);
        Optional<User> authenticatedCustomer = activeCustomer.filter(candidate -> passwordMatches);
        if (authenticatedCustomer.isEmpty()) {
            log.warn(LogMessages.CUSTOMER_LOGIN_FAILED);
            throw new InvalidCredentialsException();
        }
        loginAttemptService.resetFailedLogins(loginAttemptKey);
        log.info(LogMessages.CUSTOMER_LOGIN_SUCCEEDED);
        return customerTokenMapper.toCustomerAuthResponse(
                accessTokenService.issueCustomerAccessToken(authenticatedCustomer.get()));
    }

    private User insertNewCustomer(User newCustomer) {
        try {
            return userRepository.insert(newCustomer);
        } catch (DuplicateKeyException duplicateEmail) {
            throw rejectDuplicateRegistration();
        }
    }

    private void reserveLoginAttempt(String loginAttemptKey) {
        try {
            loginAttemptService.reserveLoginAttempt(loginAttemptKey);
        } catch (TooManyLoginAttemptsException exception) {
            log.warn(LogMessages.CUSTOMER_LOGIN_THROTTLED);
            throw exception;
        }
    }

    private static EmailAlreadyRegisteredException rejectDuplicateRegistration() {
        log.warn(LogMessages.CUSTOMER_REGISTRATION_REJECTED);
        return new EmailAlreadyRegisteredException();
    }

    private static String normalizeEmail(String email) {
        return Optional.ofNullable(email)
                .map(String::strip)
                .map(value -> value.toLowerCase(Locale.ROOT))
                .orElseGet(String::new);
    }
}
