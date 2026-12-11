package com.clothingstore.clothing_store_be.controller.auth;

import com.clothingstore.clothing_store_be.config.SecurityConfig;
import com.clothingstore.clothing_store_be.dto.auth.CustomerAuthResponse;
import com.clothingstore.clothing_store_be.dto.auth.CustomerLoginRequest;
import com.clothingstore.clothing_store_be.dto.auth.CustomerRegistrationRequest;
import com.clothingstore.clothing_store_be.exception.auth.EmailAlreadyRegisteredException;
import com.clothingstore.clothing_store_be.exception.auth.InvalidCredentialsException;
import com.clothingstore.clothing_store_be.exception.auth.TooManyLoginAttemptsException;
import com.clothingstore.clothing_store_be.service.auth.ActiveAccountAuthenticationService;
import com.clothingstore.clothing_store_be.service.auth.ActiveAdminAuthenticationService;
import com.clothingstore.clothing_store_be.service.auth.CustomerAuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@Import(SecurityConfig.class)
@WebMvcTest(CustomerAuthController.class)
class CustomerAuthControllerTest {

    private static final String REGISTER_PATH = "/api/v1/auth/customer/register";
    private static final String LOGIN_PATH = "/api/v1/auth/customer/login";
    private static final String REGISTER_BODY =
            "{\"fullName\":\"Dana Levi\",\"email\":\"dana@example.com\",\"password\":\"long-enough\"}";
    private static final String LOGIN_BODY = "{\"email\":\"dana@example.com\",\"password\":\"long-enough\"}";
    private static final Instant EXPIRES_AT = Instant.parse("2026-12-12T10:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CustomerAuthService customerAuthService;

    @MockitoBean
    private ActiveAdminAuthenticationService activeAdminAuthenticationService;

    @MockitoBean
    private ActiveAccountAuthenticationService activeAccountAuthenticationService;

    private ResultActions postJson(String path, String body) throws Exception {
        return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void registrationReturns201WithTheTokenAndNoStore() throws Exception {
        when(customerAuthService.registerCustomer(
                new CustomerRegistrationRequest("Dana Levi", "dana@example.com", "long-enough", null)))
                .thenReturn(new CustomerAuthResponse("a.b.c", "Bearer", EXPIRES_AT));

        postJson(REGISTER_PATH, REGISTER_BODY)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").value("a.b.c"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresAt").value("2026-12-12T10:00:00Z"))
                .andExpect(header().string("Cache-Control", containsString("no-store")));
    }

    @Test
    void invalidRegistrationListsEveryInvalidFieldWithoutCallingTheService() throws Exception {
        postJson(REGISTER_PATH, "{\"fullName\":\"D\",\"email\":\"not-an-email\",\"password\":\"short\",\"phone\":\"abc\"}")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[?(@.field == 'fullName')].message")
                        .value("must be between 2 and 100 characters"))
                .andExpect(jsonPath("$.errors[?(@.field == 'email')].message")
                        .value("must be a well-formed email address"))
                .andExpect(jsonPath("$.errors[?(@.field == 'password')].message")
                        .value("must be between 8 and 128 characters"))
                .andExpect(jsonPath("$.errors[?(@.field == 'phone')].message").value("must be a valid phone number"));

        verifyNoInteractions(customerAuthService);
    }

    @Test
    void missingRequiredRegistrationFieldsAreRejected() throws Exception {
        postJson(REGISTER_PATH, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[?(@.field == 'fullName')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field == 'email')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field == 'password')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field == 'phone')]").doesNotExist());

        verifyNoInteractions(customerAuthService);
    }

    @Test
    void passwordLongerThan128CharactersIsRejected() throws Exception {
        postJson(REGISTER_PATH, "{\"fullName\":\"Dana Levi\",\"email\":\"dana@example.com\",\"password\":\""
                + "p".repeat(129) + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[?(@.field == 'password')].message")
                        .value("must be between 8 and 128 characters"));
    }

    @Test
    void duplicateEmailReturns409() throws Exception {
        when(customerAuthService.registerCustomer(any())).thenThrow(new EmailAlreadyRegisteredException());

        postJson(REGISTER_PATH, REGISTER_BODY)
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_REGISTERED"))
                .andExpect(jsonPath("$.detail").value("An account with this email address already exists."));
    }

    @Test
    void loginReturnsTheToken() throws Exception {
        when(customerAuthService.loginCustomer(new CustomerLoginRequest("dana@example.com", "long-enough")))
                .thenReturn(new CustomerAuthResponse("a.b.c", "Bearer", EXPIRES_AT));

        postJson(LOGIN_PATH, LOGIN_BODY)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("a.b.c"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(header().string("Cache-Control", containsString("no-store")));
    }

    @Test
    void invalidLoginBodyIsRejected() throws Exception {
        postJson(LOGIN_PATH, "{\"email\":\"\",\"password\":\"\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[?(@.field == 'email')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field == 'password')]").exists());

        verifyNoInteractions(customerAuthService);
    }

    @Test
    void invalidCredentialsReturnGeneric401() throws Exception {
        when(customerAuthService.loginCustomer(any())).thenThrow(new InvalidCredentialsException());

        postJson(LOGIN_PATH, LOGIN_BODY)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.detail").value("The email or password is incorrect."));
    }

    @Test
    void throttledLoginReturns429WithRetryAfter() throws Exception {
        when(customerAuthService.loginCustomer(any())).thenThrow(new TooManyLoginAttemptsException(90));

        postJson(LOGIN_PATH, LOGIN_BODY)
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "90"))
                .andExpect(jsonPath("$.code").value("TOO_MANY_LOGIN_ATTEMPTS"))
                .andExpect(jsonPath("$.retryAfterSeconds").value(90));
    }

    @Test
    void staleAuthorizationHeaderDoesNotBlockRegistration() throws Exception {
        when(customerAuthService.registerCustomer(any())).thenReturn(new CustomerAuthResponse("a.b.c", "Bearer", EXPIRES_AT));

        mockMvc.perform(post(REGISTER_PATH).header("Authorization", "Bearer expired.or.garbage")
                        .contentType(MediaType.APPLICATION_JSON).content(REGISTER_BODY))
                .andExpect(status().isCreated());
    }
}
