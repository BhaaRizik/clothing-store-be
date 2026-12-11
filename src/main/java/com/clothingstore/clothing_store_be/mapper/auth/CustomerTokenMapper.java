package com.clothingstore.clothing_store_be.mapper.auth;

import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import com.clothingstore.clothing_store_be.dto.auth.CustomerAuthResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.security.oauth2.jwt.Jwt;

@Mapper(componentModel = "spring")
public interface CustomerTokenMapper {

    @Mapping(target = "accessToken", source = "tokenValue")
    @Mapping(target = "tokenType", constant = SecurityConstants.BEARER_TOKEN_TYPE)
    @Mapping(target = "expiresAt", source = "expiresAt")
    CustomerAuthResponse toCustomerAuthResponse(Jwt accessToken);
}
