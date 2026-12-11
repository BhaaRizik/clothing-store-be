package com.clothingstore.clothing_store_be.service.auth;

import com.clothingstore.clothing_store_be.exception.auth.AccountAccessRevokedException;
import com.clothingstore.clothing_store_be.mapper.auth.UserAuthenticationMapper;
import com.clothingstore.clothing_store_be.service.account.CustomerAccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ActiveAccountAuthenticationService {

    private final CustomerAccountService customerAccountService;
    private final UserAuthenticationMapper userAuthenticationMapper;

    public JwtAuthenticationToken authenticateActiveAccount(Jwt accessToken) {
        return customerAccountService.findActiveAccount(accessToken.getSubject())
                .map(activeAccount -> userAuthenticationMapper.toUserAuthentication(accessToken, activeAccount))
                .orElseThrow(AccountAccessRevokedException::new);
    }
}
