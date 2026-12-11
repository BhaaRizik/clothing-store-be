package com.clothingstore.clothing_store_be.controller.auth;

import com.clothingstore.clothing_store_be.config.SecurityConfig;
import com.clothingstore.clothing_store_be.dto.auth.AdminLoginRequest;
import com.clothingstore.clothing_store_be.dto.auth.AdminLoginResponse;
import com.clothingstore.clothing_store_be.exception.auth.InvalidCredentialsException;
import com.clothingstore.clothing_store_be.exception.auth.TooManyLoginAttemptsException;
import com.clothingstore.clothing_store_be.service.auth.ActiveAccountAuthenticationService;
import com.clothingstore.clothing_store_be.service.auth.ActiveAdminAuthenticationService;
import com.clothingstore.clothing_store_be.service.auth.AdminAuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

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
@WebMvcTest(AdminAuthController.class)
class AdminAuthControllerTest {

    private static final String LOGIN_BODY = "{\"email\":\"admin@example.test\",\"password\":\"secret-password\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdminAuthService adminAuthService;

    @MockitoBean
    private ActiveAdminAuthenticationService activeAdminAuthenticationService;

    @MockitoBean
    private ActiveAccountAuthenticationService activeAccountAuthenticationService;

    @Test
    void returnsTheTokenResponse() throws Exception {
        when(adminAuthService.loginAdmin(new AdminLoginRequest("admin@example.test", "secret-password")))
                .thenReturn(new AdminLoginResponse("a.b.c", "Bearer", Instant.parse("2026-03-01T12:00:00Z")));

        mockMvc.perform(post("/api/v1/auth/admin/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("a.b.c"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresAt").value("2026-03-01T12:00:00Z"));
    }

    @Test
    void invalidBodyReturnsValidationErrorsWithoutCallingTheService() throws Exception {
        mockMvc.perform(post("/api/v1/auth/admin/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + "a".repeat(250) + "@example.test\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[?(@.field == 'email')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field == 'password')].message").value("must not be blank"));

        verifyNoInteractions(adminAuthService);
    }

    @Test
    void invalidCredentialsReturnGeneric401() throws Exception {
        when(adminAuthService.loginAdmin(any())).thenThrow(new InvalidCredentialsException());

        mockMvc.perform(post("/api/v1/auth/admin/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN_BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.title").value("Invalid credentials"))
                .andExpect(jsonPath("$.detail").value("The email or password is incorrect."));
    }

    @Test
    void throttledLoginReturns429WithRetryAfter() throws Exception {
        when(adminAuthService.loginAdmin(any())).thenThrow(new TooManyLoginAttemptsException(321));

        mockMvc.perform(post("/api/v1/auth/admin/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN_BODY))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "321"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("TOO_MANY_LOGIN_ATTEMPTS"))
                .andExpect(jsonPath("$.retryAfterSeconds").value(321));
    }

    @Test
    void staleAuthorizationHeaderDoesNotBlockLogin() throws Exception {
        when(adminAuthService.loginAdmin(any()))
                .thenReturn(new AdminLoginResponse("a.b.c", "Bearer", Instant.parse("2026-03-01T12:00:00Z")));

        mockMvc.perform(post("/api/v1/auth/admin/login").header("Authorization", "Bearer expired.or.garbage")
                        .contentType(MediaType.APPLICATION_JSON).content(LOGIN_BODY))
                .andExpect(status().isOk());
    }
}
