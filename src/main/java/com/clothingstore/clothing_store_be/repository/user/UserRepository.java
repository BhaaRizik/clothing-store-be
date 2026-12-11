package com.clothingstore.clothing_store_be.repository.user;

import com.clothingstore.clothing_store_be.model.user.User;
import com.clothingstore.clothing_store_be.model.user.UserRole;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface UserRepository extends MongoRepository<User, String> {

    Optional<User> findByIdAndActiveTrueAndRole(String id, UserRole role);

    Optional<User> findByIdAndActiveTrue(String id);

    Optional<User> findByEmailAndActiveTrueAndRole(String email, UserRole role);

    boolean existsByEmail(String email);
}
