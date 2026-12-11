package com.clothingstore.clothing_store_be.mapper.user;

import com.clothingstore.clothing_store_be.dto.account.CustomerProfileResponse;
import com.clothingstore.clothing_store_be.dto.admin.AdminProfileResponse;
import com.clothingstore.clothing_store_be.dto.auth.CustomerRegistrationRequest;
import com.clothingstore.clothing_store_be.model.user.User;
import com.clothingstore.clothing_store_be.model.user.UserRole;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class UserMapperTest {

    private final UserMapper userMapper = new UserMapperImpl();

    @Test
    void mapsOnlyIdEmailAndRoleName() {
        User admin = new User("650000000000000000000001", "admin@example.test", null, null, "$2y$12$hash", UserRole.ADMIN, true,
                Instant.EPOCH, Instant.EPOCH);

        assertThat(userMapper.toAdminProfileResponse(admin))
                .isEqualTo(new AdminProfileResponse("650000000000000000000001", "admin@example.test", "ADMIN"));
    }

    @Test
    void mapsAMissingRoleToNull() {
        User user = new User("650000000000000000000001", "admin@example.test", null, null, null, null, true, null, null);

        assertThat(userMapper.toAdminProfileResponse(user).role()).isNull();
    }

    @Test
    void customerProfileExposesOnlyNameEmailAndPhoneAndKeepsAMissingPhoneNull() {
        User customer = new User("650000000000000000000002", "dana@example.com", "Dana Levi", null, "$2a$10$hash",
                UserRole.CUSTOMER, true, Instant.EPOCH, Instant.EPOCH);

        assertThat(userMapper.toCustomerProfileResponse(customer))
                .isEqualTo(new CustomerProfileResponse("Dana Levi", "dana@example.com", null));
    }

    @Test
    void newCustomerUsesTheNormalizedEmailAndHashAndNeverThePlainPassword() {
        Instant registeredAt = Instant.parse("2026-12-11T10:00:00Z");

        User newCustomer = userMapper.toNewCustomer(
                new CustomerRegistrationRequest("Dana Levi", "Dana@Example.com", "plain-password", "0501234567"),
                "dana@example.com", "$2a$10$hash", registeredAt);

        assertThat(newCustomer).isEqualTo(new User(null, "dana@example.com", "Dana Levi", "0501234567", "$2a$10$hash",
                UserRole.CUSTOMER, true, registeredAt, registeredAt));
    }
}
