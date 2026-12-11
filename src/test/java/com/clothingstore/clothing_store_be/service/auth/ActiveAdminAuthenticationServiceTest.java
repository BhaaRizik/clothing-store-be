package com.clothingstore.clothing_store_be.service.auth;

import com.clothingstore.clothing_store_be.exception.auth.AdminAccessRevokedException;
import com.clothingstore.clothing_store_be.mapper.auth.UserAuthenticationMapperImpl;
import com.clothingstore.clothing_store_be.model.user.User;
import com.clothingstore.clothing_store_be.model.user.UserRole;
import com.clothingstore.clothing_store_be.service.admin.AdminAccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ActiveAdminAuthenticationServiceTest {

    private static final String USER_ID = "650000000000000000000001";

    @Mock
    private AdminAccountService adminAccountService;

    private ActiveAdminAuthenticationService activeAdminAuthenticationService;

    @BeforeEach
    void createService() {
        activeAdminAuthenticationService =
                new ActiveAdminAuthenticationService(adminAccountService, new UserAuthenticationMapperImpl());
    }

    private static Jwt accessToken(String subject, List<String> roles) {
        return Jwt.withTokenValue("header.payload.signature-value").header("alg", "HS256")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(600))
                .subject(subject).claim("roles", roles).build();
    }

    @Test
    void authenticatesAnActiveAdminWithTheRoleFromTheDatabase() {
        Jwt token = accessToken(USER_ID, List.of("CUSTOMER"));
        when(adminAccountService.findActiveAdmin(USER_ID)).thenReturn(Optional.of(
                new User(USER_ID, "admin@example.test", null, null, "$2y$12$hash", UserRole.ADMIN, true, Instant.EPOCH, Instant.EPOCH)));

        JwtAuthenticationToken authentication = activeAdminAuthenticationService.authenticateActiveAdmin(token);

        assertThat(authentication.isAuthenticated()).isTrue();
        assertThat(authentication.getName()).isEqualTo(USER_ID);
        assertThat(authentication.getToken()).isSameAs(token);
        assertThat(authentication.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ADMIN");
    }

    @Test
    void rejectsATokenWhoseUserIsNoLongerAnActiveAdminEvenWithAnAdminRolesClaim() {
        Jwt token = accessToken(USER_ID, List.of("ADMIN"));
        when(adminAccountService.findActiveAdmin(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> activeAdminAuthenticationService.authenticateActiveAdmin(token))
                .isInstanceOf(AdminAccessRevokedException.class)
                .isInstanceOf(AuthenticationException.class);
        verify(adminAccountService).findActiveAdmin(USER_ID);
    }
}
