package com.clothingstore.clothing_store_be.mapper.user;

import com.clothingstore.clothing_store_be.dto.admin.AdminProfileResponse;
import com.clothingstore.clothing_store_be.model.user.User;
import com.clothingstore.clothing_store_be.model.user.UserRole;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class UserMapperTest {

    private final UserMapper userMapper = new UserMapperImpl();

    @Test
    void mapsOnlyIdEmailAndRoleName() {
        User admin = new User("650000000000000000000001", "admin@example.test", "$2y$12$hash", UserRole.ADMIN, true,
                Instant.EPOCH, Instant.EPOCH);

        assertThat(userMapper.toAdminProfileResponse(admin))
                .isEqualTo(new AdminProfileResponse("650000000000000000000001", "admin@example.test", "ADMIN"));
    }

    @Test
    void mapsAMissingRoleToNull() {
        User user = new User("650000000000000000000001", "admin@example.test", null, null, true, null, null);

        assertThat(userMapper.toAdminProfileResponse(user).role()).isNull();
    }
}
