package com.clothingstore.clothing_store_be.service.account;

import com.clothingstore.clothing_store_be.constants.LogMessages;
import com.clothingstore.clothing_store_be.dto.account.CustomerProfileResponse;
import com.clothingstore.clothing_store_be.exception.auth.AuthenticationRequiredException;
import com.clothingstore.clothing_store_be.mapper.user.UserMapper;
import com.clothingstore.clothing_store_be.model.user.User;
import com.clothingstore.clothing_store_be.model.user.UserRole;
import com.clothingstore.clothing_store_be.repository.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.function.Predicate;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerAccountService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    public Optional<User> findActiveAccount(String userId) {
        Optional<User> activeAccount = Optional.ofNullable(userId)
                .filter(Predicate.not(String::isBlank))
                .flatMap(userRepository::findByIdAndActiveTrue);
        if (activeAccount.isEmpty()) {
            log.warn(LogMessages.ACCOUNT_ACCESS_REVOKED, userId);
        }
        return activeAccount;
    }

    public CustomerProfileResponse getCurrentCustomerProfile(String customerId) {
        return Optional.ofNullable(customerId)
                .filter(Predicate.not(String::isBlank))
                .flatMap(id -> userRepository.findByIdAndActiveTrueAndRole(id, UserRole.CUSTOMER))
                .map(userMapper::toCustomerProfileResponse)
                .orElseThrow(AuthenticationRequiredException::new);
    }
}
