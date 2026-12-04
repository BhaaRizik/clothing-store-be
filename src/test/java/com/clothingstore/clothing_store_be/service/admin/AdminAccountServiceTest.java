package com.clothingstore.clothing_store_be.service.admin;

import com.clothingstore.clothing_store_be.dto.admin.AdminProfileResponse;
import com.clothingstore.clothing_store_be.mapper.user.UserMapperImpl;
import com.clothingstore.clothing_store_be.model.user.User;
import com.clothingstore.clothing_store_be.model.user.UserRole;
import com.clothingstore.clothing_store_be.repository.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminAccountServiceTest {

    private static final String USER_ID = "650000000000000000000001";

    @Mock
    private UserRepository userRepository;

    private AdminAccountService adminAccountService;

    @BeforeEach
    void createService() {
        adminAccountService = new AdminAccountService(userRepository, new UserMapperImpl());
    }

    private static User user(UserRole role, boolean active) {
        return new User(USER_ID, "admin@example.test", "$2y$12$hash", role, active, Instant.EPOCH, Instant.EPOCH);
    }

    @Test
    void returnsTheProfileOfAnActiveAdmin() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user(UserRole.ADMIN, true)));

        assertThat(adminAccountService.findCurrentAdmin(USER_ID))
                .contains(new AdminProfileResponse(USER_ID, "admin@example.test", "ADMIN"));
    }

    @Test
    void returnsEmptyForADeletedUser() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThat(adminAccountService.findCurrentAdmin(USER_ID)).isEmpty();
    }

    @Test
    void returnsEmptyForAnInactiveAdmin() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user(UserRole.ADMIN, false)));

        assertThat(adminAccountService.findCurrentAdmin(USER_ID)).isEmpty();
    }

    @Test
    void returnsEmptyForAUserWhoIsNoLongerAnAdmin() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user(UserRole.CUSTOMER, true)));

        assertThat(adminAccountService.findCurrentAdmin(USER_ID)).isEmpty();
    }

    @Test
    void returnsEmptyWithoutLookupForAMissingSubject() {
        assertThat(adminAccountService.findCurrentAdmin(null)).isEmpty();
        verifyNoInteractions(userRepository);
    }
}
