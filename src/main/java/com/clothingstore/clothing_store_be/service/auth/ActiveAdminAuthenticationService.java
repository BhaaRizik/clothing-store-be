package com.clothingstore.clothing_store_be.service.auth;

import com.clothingstore.clothing_store_be.exception.auth.AdminAccessRevokedException;
import com.clothingstore.clothing_store_be.mapper.auth.AdminAuthenticationMapper;
import com.clothingstore.clothing_store_be.service.admin.AdminAccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ActiveAdminAuthenticationService {

    private final AdminAccountService adminAccountService;
    private final AdminAuthenticationMapper adminAuthenticationMapper;

    public JwtAuthenticationToken authenticateActiveAdmin(Jwt accessToken) {
        return adminAccountService.findActiveAdmin(accessToken.getSubject())
                .map(activeAdmin -> adminAuthenticationMapper.toAdminAuthentication(accessToken, activeAdmin))
                .orElseThrow(AdminAccessRevokedException::new);
    }
}
