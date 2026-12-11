package com.clothingstore.clothing_store_be.model.user;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("users")
public record User(
        @Id String id,
        @Indexed(unique = true, name = "uk_users_email") String email,
        String fullName,
        String phone,
        String passwordHash,
        UserRole role,
        boolean active,
        Instant createdAt,
        Instant updatedAt) {
}
