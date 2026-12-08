package com.clothingstore.clothing_store_be.service.auth;

import com.clothingstore.clothing_store_be.constants.ErrorMessages;
import com.clothingstore.clothing_store_be.constants.LogMessages;
import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import com.clothingstore.clothing_store_be.model.user.User;
import com.clothingstore.clothing_store_be.model.user.UserRole;
import com.clothingstore.clothing_store_be.repository.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ActiveAdminAuthenticationService {

    private final UserRepository userRepository;

    public JwtAuthenticationToken authenticateActiveAdmin(Jwt accessToken) {
        String userId = Optional.ofNullable(accessToken.getSubject())
                .filter(subject -> !subject.isBlank())
                .orElseThrow(ActiveAdminAuthenticationService::rejectTokenWithoutSubject);
        User activeAdmin = userRepository.findByIdAndActiveTrueAndRole(userId, UserRole.ADMIN)
                .orElseThrow(() -> rejectRevokedAdmin(userId));
        SimpleGrantedAuthority roleAuthority =
                new SimpleGrantedAuthority(SecurityConstants.ROLE_AUTHORITY_PREFIX + activeAdmin.role().name());
        return new JwtAuthenticationToken(accessToken, List.of(roleAuthority), userId);
    }

    private static InvalidBearerTokenException rejectTokenWithoutSubject() {
        log.warn(LogMessages.ADMIN_TOKEN_WITHOUT_SUBJECT_REJECTED);
        return new InvalidBearerTokenException(ErrorMessages.ADMIN_ACCESS_REVOKED_DETAIL);
    }

    private static InvalidBearerTokenException rejectRevokedAdmin(String userId) {
        log.warn(LogMessages.ADMIN_ACCESS_REVOKED, userId);
        return new InvalidBearerTokenException(ErrorMessages.ADMIN_ACCESS_REVOKED_DETAIL);
    }
}
