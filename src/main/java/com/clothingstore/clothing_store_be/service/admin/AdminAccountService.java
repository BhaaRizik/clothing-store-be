package com.clothingstore.clothing_store_be.service.admin;

import com.clothingstore.clothing_store_be.dto.admin.AdminProfileResponse;
import com.clothingstore.clothing_store_be.mapper.user.UserMapper;
import com.clothingstore.clothing_store_be.model.user.User;
import com.clothingstore.clothing_store_be.model.user.UserRole;
import com.clothingstore.clothing_store_be.repository.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AdminAccountService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    public Optional<AdminProfileResponse> findCurrentAdmin(String userId) {
        return Optional.ofNullable(userId)
                .flatMap(userRepository::findById)
                .filter(User::active)
                .filter(user -> user.role() == UserRole.ADMIN)
                .map(userMapper::toAdminProfileResponse);
    }
}
