package com.clothingstore.clothing_store_be.controller.admin;

import com.clothingstore.clothing_store_be.config.SecurityConfig;
import com.clothingstore.clothing_store_be.dto.admin.AdminProfileResponse;
import com.clothingstore.clothing_store_be.service.admin.AdminAccountService;
import com.clothingstore.clothing_store_be.service.auth.ActiveAccountAuthenticationService;
import com.clothingstore.clothing_store_be.service.auth.ActiveAdminAuthenticationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@Import(SecurityConfig.class)
@WebMvcTest(AdminAccountController.class)
class AdminAccountControllerTest {

    private static final String USER_ID = "650000000000000000000001";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdminAccountService adminAccountService;

    @MockitoBean
    private ActiveAdminAuthenticationService activeAdminAuthenticationService;

    @MockitoBean
    private ActiveAccountAuthenticationService activeAccountAuthenticationService;

    @Test
    void returnsTheProfileForAnAdminToken() throws Exception {
        when(adminAccountService.findCurrentAdmin(USER_ID))
                .thenReturn(Optional.of(new AdminProfileResponse(USER_ID, "admin@example.test", "ADMIN")));

        mockMvc.perform(get("/api/v1/admin/me")
                        .with(jwt().jwt(token -> token.subject(USER_ID)).authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(USER_ID))
                .andExpect(jsonPath("$.email").value("admin@example.test"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(header().string("Cache-Control", containsString("no-store")));
    }

    @Test
    void unknownOrInactiveAccountReturns401() throws Exception {
        when(adminAccountService.findCurrentAdmin(USER_ID)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/admin/me")
                        .with(jwt().jwt(token -> token.subject(USER_ID)).authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"))
                .andExpect(header().string("WWW-Authenticate", "Bearer"));
    }

    @Test
    void missingTokenReturns401ProblemWithoutCallingTheService() throws Exception {
        mockMvc.perform(get("/api/v1/admin/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.title").value("Authentication required"));

        verifyNoInteractions(adminAccountService);
    }

    @Test
    void tokenWithoutTheAdminRoleReturns403ProblemWithoutCallingTheService() throws Exception {
        mockMvc.perform(get("/api/v1/admin/me")
                        .with(jwt().jwt(token -> token.subject(USER_ID)).authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"))
                .andExpect(jsonPath("$.title").value("Access denied"));

        verifyNoInteractions(adminAccountService);
    }
}
