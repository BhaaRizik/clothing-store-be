package com.clothingstore.clothing_store_be.service.auth;

import com.clothingstore.clothing_store_be.exception.auth.AccountAccessRevokedException;
import com.clothingstore.clothing_store_be.mapper.auth.UserAuthenticationMapperImpl;
import com.clothingstore.clothing_store_be.model.user.User;
import com.clothingstore.clothing_store_be.model.user.UserRole;
import com.clothingstore.clothing_store_be.service.account.CustomerAccountService;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ActiveAccountAuthenticationServiceTest {

    private static final String USER_ID = "650000000000000000000002";

    @Mock
    private CustomerAccountService customerAccountService;

    private ActiveAccountAuthenticationService activeAccountAuthenticationService;

    @BeforeEach
    void createService() {
        activeAccountAuthenticationService =
                new ActiveAccountAuthenticationService(customerAccountService, new UserAuthenticationMapperImpl());
    }

    private static Jwt accessToken(List<String> roles) {
        return Jwt.withTokenValue("header.payload.signature-value").header("alg", "HS256")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(600))
                .subject(USER_ID).claim("roles", roles).build();
    }

    private static User user(UserRole role) {
        return new User(USER_ID, "someone@example.test", null, null, "$2a$10$hash", role, true, Instant.EPOCH,
                Instant.EPOCH);
    }

    @Test
    void grantsTheRoleStoredInTheDatabaseNotTheRolesClaim() {
        when(customerAccountService.findActiveAccount(USER_ID)).thenReturn(Optional.of(user(UserRole.CUSTOMER)));

        JwtAuthenticationToken authentication = activeAccountAuthenticationService
                .authenticateActiveAccount(accessToken(List.of("ADMIN")));

        assertThat(authentication.getName()).isEqualTo(USER_ID);
        assertThat(authentication.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_CUSTOMER");
    }

    @Test
    void activeAdminIsAuthenticatedAsAdminSoCustomerOnlyRulesDenyIt() {
        when(customerAccountService.findActiveAccount(USER_ID)).thenReturn(Optional.of(user(UserRole.ADMIN)));

        JwtAuthenticationToken authentication = activeAccountAuthenticationService
                .authenticateActiveAccount(accessToken(List.of("CUSTOMER")));

        assertThat(authentication.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ADMIN");
    }

    @Test
    void deletedOrInactiveAccountIsRejectedAsAnAuthenticationFailure() {
        when(customerAccountService.findActiveAccount(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> activeAccountAuthenticationService.authenticateActiveAccount(accessToken(List.of("CUSTOMER"))))
                .isInstanceOf(AccountAccessRevokedException.class)
                .isInstanceOf(AuthenticationException.class);
    }
}
