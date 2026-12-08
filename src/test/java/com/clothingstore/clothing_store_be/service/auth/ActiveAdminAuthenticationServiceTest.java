package com.clothingstore.clothing_store_be.service.auth;

import com.clothingstore.clothing_store_be.model.user.User;
import com.clothingstore.clothing_store_be.model.user.UserRole;
import com.clothingstore.clothing_store_be.repository.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith({MockitoExtension.class, OutputCaptureExtension.class})
class ActiveAdminAuthenticationServiceTest {

    private static final String USER_ID = "650000000000000000000001";
    private static final String TOKEN_VALUE = "header.payload.signature-value";

    @Mock
    private UserRepository userRepository;

    private ActiveAdminAuthenticationService activeAdminAuthenticationService;

    @BeforeEach
    void createService() {
        activeAdminAuthenticationService = new ActiveAdminAuthenticationService(userRepository);
    }

    private static Jwt accessToken(Consumer<Jwt.Builder> customizer) {
        Jwt.Builder builder = Jwt.withTokenValue(TOKEN_VALUE).header("alg", "HS256")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(600));
        customizer.accept(builder);
        return builder.build();
    }

    private static Jwt accessToken(String subject, List<String> roles) {
        return accessToken(builder -> builder.subject(subject).claim("roles", roles));
    }

    private static User user(UserRole role) {
        return new User(USER_ID, "admin@example.test", "$2y$12$hash", role, true, Instant.EPOCH, Instant.EPOCH);
    }

    @Test
    void authenticatesAnActiveAdminWithTheRoleFromTheDatabase() {
        Jwt token = accessToken(USER_ID, List.of("CUSTOMER"));
        when(userRepository.findByIdAndActiveTrueAndRole(USER_ID, UserRole.ADMIN))
                .thenReturn(Optional.of(user(UserRole.ADMIN)));

        JwtAuthenticationToken authentication = activeAdminAuthenticationService.authenticateActiveAdmin(token);

        assertThat(authentication.isAuthenticated()).isTrue();
        assertThat(authentication.getName()).isEqualTo(USER_ID);
        assertThat(authentication.getToken()).isSameAs(token);
        assertThat(authentication.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ADMIN");
    }

    @Test
    void ignoresAnAdminRolesClaimWhenTheDatabaseHasNoActiveAdmin(CapturedOutput output) {
        Jwt token = accessToken(USER_ID, List.of("ADMIN"));
        when(userRepository.findByIdAndActiveTrueAndRole(USER_ID, UserRole.ADMIN)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> activeAdminAuthenticationService.authenticateActiveAdmin(token))
                .isInstanceOf(AuthenticationException.class);

        verify(userRepository).findByIdAndActiveTrueAndRole(USER_ID, UserRole.ADMIN);
        verifyNoMoreInteractions(userRepository);
        assertThat(output.getAll()).contains("Admin access token rejected").contains(USER_ID)
                .doesNotContain(TOKEN_VALUE).doesNotContain("admin@example.test");
    }

    @Test
    void rejectsATokenWithoutASubjectWithoutQueryingTheDatabase(CapturedOutput output) {
        Jwt token = accessToken(builder -> builder.claim("roles", List.of("ADMIN")));

        assertThatThrownBy(() -> activeAdminAuthenticationService.authenticateActiveAdmin(token))
                .isInstanceOf(AuthenticationException.class);

        verifyNoInteractions(userRepository);
        assertThat(output.getAll()).contains("Admin access token rejected").doesNotContain(TOKEN_VALUE);
    }

    @Test
    void rejectsABlankSubjectWithoutQueryingTheDatabase() {
        for (String blankSubject : List.of("", "   ")) {
            Jwt token = accessToken(blankSubject, List.of("ADMIN"));

            assertThatThrownBy(() -> activeAdminAuthenticationService.authenticateActiveAdmin(token))
                    .as("subject '%s'", blankSubject)
                    .isInstanceOf(AuthenticationException.class);
        }

        verifyNoInteractions(userRepository);
    }
}
