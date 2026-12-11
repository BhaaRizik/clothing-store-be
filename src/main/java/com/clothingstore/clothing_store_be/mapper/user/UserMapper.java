package com.clothingstore.clothing_store_be.mapper.user;

import com.clothingstore.clothing_store_be.dto.account.CustomerProfileResponse;
import com.clothingstore.clothing_store_be.dto.admin.AdminProfileResponse;
import com.clothingstore.clothing_store_be.dto.auth.CustomerRegistrationRequest;
import com.clothingstore.clothing_store_be.model.user.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.Instant;

@Mapper(componentModel = "spring")
public interface UserMapper {

    AdminProfileResponse toAdminProfileResponse(User user);

    CustomerProfileResponse toCustomerProfileResponse(User user);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "email", source = "normalizedEmail")
    @Mapping(target = "fullName", source = "registrationRequest.fullName")
    @Mapping(target = "phone", source = "registrationRequest.phone")
    @Mapping(target = "passwordHash", source = "passwordHash")
    @Mapping(target = "role", constant = "CUSTOMER")
    @Mapping(target = "active", constant = "true")
    @Mapping(target = "createdAt", source = "registeredAt")
    @Mapping(target = "updatedAt", source = "registeredAt")
    User toNewCustomer(CustomerRegistrationRequest registrationRequest, String normalizedEmail, String passwordHash,
            Instant registeredAt);
}
