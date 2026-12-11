package com.clothingstore.clothing_store_be.mapper.auth;

import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import com.clothingstore.clothing_store_be.model.user.User;
import org.mapstruct.Mapper;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.List;

@Mapper(componentModel = "spring")
public interface UserAuthenticationMapper {

    default JwtAuthenticationToken toUserAuthentication(Jwt accessToken, User activeUser) {
        SimpleGrantedAuthority roleAuthority =
                new SimpleGrantedAuthority(SecurityConstants.ROLE_AUTHORITY_PREFIX + activeUser.role().name());
        return new JwtAuthenticationToken(accessToken, List.of(roleAuthority), activeUser.id());
    }
}
