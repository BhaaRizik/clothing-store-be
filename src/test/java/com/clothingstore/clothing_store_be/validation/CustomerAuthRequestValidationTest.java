package com.clothingstore.clothing_store_be.validation;

import com.clothingstore.clothing_store_be.dto.auth.CustomerLoginRequest;
import com.clothingstore.clothing_store_be.dto.auth.CustomerRegistrationRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class CustomerAuthRequestValidationTest {

    private static final String NAME = "Dana Levi";
    private static final String EMAIL = "dana@example.com";
    private static final String PASSWORD = "long-enough";

    private ValidatorFactory validatorFactory;
    private Validator validator;

    @BeforeEach
    void createValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterEach
    void closeValidator() {
        validatorFactory.close();
    }

    private <T> Set<String> invalidFields(T request) {
        return validator.validate(request).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(Collectors.toSet());
    }

    private Set<String> invalidRegistrationFields(String fullName, String email, String password, String phone) {
        return invalidFields(new CustomerRegistrationRequest(fullName, email, password, phone));
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 100})
    void fullNameAtTheLengthBoundsIsValid(int length) {
        assertThat(invalidRegistrationFields("n".repeat(length), EMAIL, PASSWORD, null)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"n", "   ", ""})
    void tooShortOrBlankFullNameIsRejected(String fullName) {
        assertThat(invalidRegistrationFields(fullName, EMAIL, PASSWORD, null)).containsExactly("fullName");
    }

    @Test
    void fullNameLongerThan100CharactersIsRejected() {
        assertThat(invalidRegistrationFields("n".repeat(101), EMAIL, PASSWORD, null)).containsExactly("fullName");
    }

    @ParameterizedTest
    @ValueSource(ints = {8, 128})
    void passwordAtTheLengthBoundsIsValid(int length) {
        assertThat(invalidRegistrationFields(NAME, EMAIL, "p".repeat(length), null)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {7, 129})
    void passwordOutsideTheLengthBoundsIsRejected(int length) {
        assertThat(invalidRegistrationFields(NAME, EMAIL, "p".repeat(length), null)).containsExactly("password");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"1234567", "+972 50-123-4567", "(03) 123-4567", "+12345678901234567890"})
    void missingOrWellFormedPhoneIsValid(String phone) {
        assertThat(invalidRegistrationFields(NAME, EMAIL, PASSWORD, phone)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "123456", "123456789012345678901", "++972501234567", "050 123 4567 ext 2"})
    void emptyOrMalformedPhoneIsRejected(String phone) {
        assertThat(invalidRegistrationFields(NAME, EMAIL, PASSWORD, phone)).containsExactly("phone");
    }

    @Test
    void emailLongerThan254CharactersIsRejected() {
        String longEmail = "a".repeat(64) + "@" + "b".repeat(63) + "." + "c".repeat(63) + "." + "d".repeat(61) + ".com";

        assertThat(longEmail).hasSizeGreaterThan(254);
        assertThat(invalidRegistrationFields(NAME, longEmail, PASSWORD, null)).containsExactly("email");
    }

    @Test
    void loginRequiresEmailAndPasswordButNoMinimumPasswordLength() {
        assertThat(invalidFields(new CustomerLoginRequest(null, null))).containsExactlyInAnyOrder("email", "password");
        assertThat(invalidFields(new CustomerLoginRequest("not-an-email", "x"))).containsExactly("email");
        assertThat(invalidFields(new CustomerLoginRequest(EMAIL, "x"))).isEmpty();
    }

    @Test
    void loginPasswordLongerThan128CharactersIsRejected() {
        assertThat(invalidFields(new CustomerLoginRequest(EMAIL, "p".repeat(129)))).containsExactly("password");
    }
}
