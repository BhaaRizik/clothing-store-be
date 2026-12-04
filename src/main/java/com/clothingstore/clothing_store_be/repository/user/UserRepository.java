package com.clothingstore.clothing_store_be.repository.user;

import com.clothingstore.clothing_store_be.model.user.User;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface UserRepository extends MongoRepository<User, String> {

    Optional<User> findByEmail(String email);
}
