package com.clothingstore.clothing_store_be.service.account;

import com.clothingstore.clothing_store_be.dto.account.CustomerProfileResponse;
import com.clothingstore.clothing_store_be.exception.auth.AuthenticationRequiredException;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerAccountServiceTest {

    private static final String CUSTOMER_ID = "650000000000000000000002";

    @Mock
    private UserRepository userRepository;

    private CustomerAccountService customerAccountService;

    @BeforeEach
    void createService() {
        customerAccountService = new CustomerAccountService(userRepository, new UserMapperImpl());
    }

    private static User customer() {
        return new User(CUSTOMER_ID, "dana@example.com", "Dana Levi", "0501234567", "$2a$10$hash", UserRole.CUSTOMER,
                true, Instant.EPOCH, Instant.EPOCH);
    }

    @Test
    void findsAnActiveAccountOfAnyRoleById() {
        when(userRepository.findByIdAndActiveTrue(CUSTOMER_ID)).thenReturn(Optional.of(customer()));

        assertThat(customerAccountService.findActiveAccount(CUSTOMER_ID)).contains(customer());
    }

    @Test
    void blankOrMissingSubjectFindsNothingWithoutQuerying() {
        assertThat(customerAccountService.findActiveAccount(" ")).isEmpty();
        assertThat(customerAccountService.findActiveAccount(null)).isEmpty();

        verifyNoInteractions(userRepository);
    }

    @Test
    void currentProfileComesFromTheActiveCustomerDocument() {
        when(userRepository.findByIdAndActiveTrueAndRole(CUSTOMER_ID, UserRole.CUSTOMER))
                .thenReturn(Optional.of(customer()));

        assertThat(customerAccountService.getCurrentCustomerProfile(CUSTOMER_ID))
                .isEqualTo(new CustomerProfileResponse("Dana Levi", "dana@example.com", "0501234567"));
    }

    @Test
    void currentProfileOfAMissingOrNonCustomerAccountRequiresAuthentication() {
        when(userRepository.findByIdAndActiveTrueAndRole(CUSTOMER_ID, UserRole.CUSTOMER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerAccountService.getCurrentCustomerProfile(CUSTOMER_ID))
                .isInstanceOf(AuthenticationRequiredException.class);
    }
}
