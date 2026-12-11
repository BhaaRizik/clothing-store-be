package com.clothingstore.clothing_store_be.controller.admin;

import com.clothingstore.clothing_store_be.config.SecurityConfig;
import com.clothingstore.clothing_store_be.dto.admin.AdminProfileResponse;
import com.clothingstore.clothing_store_be.service.admin.AdminAccountService;
import com.clothingstore.clothing_store_be.service.auth.ActiveAccountAuthenticationService;
import com.clothingstore.clothing_store_be.service.auth.ActiveAdminAuthenticationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(OutputCaptureExtension.class)
@ActiveProfiles("test")
@Import({SecurityConfig.class, AdminUrlRuleBypassSecurityConfiguration.class})
@WebMvcTest(AdminAccountController.class)
class AdminAccountControllerMethodSecurityTest {

    private static final String USER_ID = "650000000000000000000001";
    private static final String ME_PATH = "/api/v1/admin/me";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AdminAccountController adminAccountController;

    @MockitoBean
    private AdminAccountService adminAccountService;

    @MockitoBean
    private ActiveAdminAuthenticationService activeAdminAuthenticationService;

    @MockitoBean
    private ActiveAccountAuthenticationService activeAccountAuthenticationService;

    private static Jwt accessToken(String role) {
        return Jwt.withTokenValue("header.payload.signature").header("alg", "HS256").subject(USER_ID)
                .claim("roles", List.of(role)).issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(600)).build();
    }

    @Test
    void urlRuleIsBypassedSoOnlyMethodSecurityGuardsTheController() throws Exception {
        mockMvc.perform(get("/api/v1/admin/does-not-exist"))
                .andExpect(status().isNotFound());
    }

    @Test
    void methodSecurityDeniesACustomerTokenWith403ProblemJson(CapturedOutput output) throws Exception {
        mockMvc.perform(get(ME_PATH)
                        .with(jwt().jwt(token -> token.subject(USER_ID)).authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"))
                .andExpect(jsonPath("$.title").value("Access denied"));

        verifyNoInteractions(adminAccountService);
        assertThat(output.getAll()).doesNotContain("Unhandled").doesNotContain("Failure in @ExceptionHandler");
    }

    @Test
    void methodSecurityDeniesATokenWithoutRolesWith403ProblemJson() throws Exception {
        mockMvc.perform(get(ME_PATH).with(jwt().jwt(token -> token.subject(USER_ID)).authorities(List.of())))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

        verifyNoInteractions(adminAccountService);
    }

    @Test
    void methodSecurityTurnsAnAnonymousCallInto401ProblemJson() throws Exception {
        mockMvc.perform(get(ME_PATH))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"))
                .andExpect(header().string("WWW-Authenticate", "Bearer"));

        verifyNoInteractions(adminAccountService);
    }

    @Test
    void methodSecurityLetsAnAdminTokenThrough() throws Exception {
        when(adminAccountService.findCurrentAdmin(USER_ID))
                .thenReturn(Optional.of(new AdminProfileResponse(USER_ID, "admin@example.test", "ADMIN")));

        mockMvc.perform(get(ME_PATH)
                        .with(jwt().jwt(token -> token.subject(USER_ID)).authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void controllerBeanRejectsADirectCallWithoutTheAdminRole() {
        Jwt customerToken = accessToken("CUSTOMER");
        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(customerToken, List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER"))));
        try {
            assertThatThrownBy(() -> adminAccountController.getCurrentAdmin(customerToken))
                    .isInstanceOf(AuthorizationDeniedException.class);
        } finally {
            SecurityContextHolder.clearContext();
        }

        verifyNoInteractions(adminAccountService);
    }
}
