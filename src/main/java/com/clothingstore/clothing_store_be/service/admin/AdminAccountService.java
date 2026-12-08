package com.clothingstore.clothing_store_be.service.admin;

import com.clothingstore.clothing_store_be.constants.LogMessages;
import com.clothingstore.clothing_store_be.dto.admin.AdminProfileResponse;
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
public class AdminAccountService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    public Optional<User> findActiveAdmin(String userId) {
        Optional<User> activeAdmin = Optional.ofNullable(userId)
                .filter(Predicate.not(String::isBlank))
                .flatMap(id -> userRepository.findByIdAndActiveTrueAndRole(id, UserRole.ADMIN));
        if (activeAdmin.isEmpty()) {
            log.warn(LogMessages.ADMIN_ACCESS_REVOKED, userId);
        }
        return activeAdmin;
    }

    public Optional<AdminProfileResponse> findCurrentAdmin(String userId) {
        return findActiveAdmin(userId).map(userMapper::toAdminProfileResponse);
    }
}
