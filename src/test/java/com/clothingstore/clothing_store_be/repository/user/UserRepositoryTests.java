package com.clothingstore.clothing_store_be.repository.user;

import com.clothingstore.clothing_store_be.TestcontainersConfiguration;
import com.clothingstore.clothing_store_be.model.user.User;
import com.clothingstore.clothing_store_be.model.user.UserRole;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataMongoTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class UserRepositoryTests {

    private static final String COLLECTION = "users";
    private static final String ACTIVE_ADMIN_EMAIL = "admin@example.test";
    private static final String INACTIVE_ADMIN_EMAIL = "inactive-admin@example.test";
    private static final String CUSTOMER_EMAIL = "customer@example.test";
    private static final String ADMIN_WITHOUT_ACTIVE_FLAG_EMAIL = "no-flag-admin@example.test";

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private UserRepository userRepository;

    private final ObjectId activeAdminId = new ObjectId();
    private final ObjectId inactiveAdminId = new ObjectId();
    private final ObjectId customerId = new ObjectId();
    private final ObjectId adminWithoutActiveFlagId = new ObjectId();

    @BeforeEach
    void seed() {
        mongoTemplate.getCollection(COLLECTION).deleteMany(new Document());
        mongoTemplate.getCollection(COLLECTION).insertMany(List.of(
                user(activeAdminId, ACTIVE_ADMIN_EMAIL, "ADMIN", true),
                user(inactiveAdminId, INACTIVE_ADMIN_EMAIL, "ADMIN", false),
                user(customerId, CUSTOMER_EMAIL, "CUSTOMER", true),
                user(adminWithoutActiveFlagId, ADMIN_WITHOUT_ACTIVE_FLAG_EMAIL, "ADMIN", null)));
    }

    private static Document user(ObjectId id, String email, String role, Boolean active) {
        Date created = Date.from(Instant.parse("2026-01-10T00:00:00Z"));
        return new Document("_id", id).append("email", email).append("passwordHash", "$2y$12$hash")
                .append("role", role).append("active", active)
                .append("createdAt", created).append("updatedAt", created);
    }

    @Test
    void findsAnActiveAdminById() {
        assertThat(userRepository.findByIdAndActiveTrueAndRole(activeAdminId.toHexString(), UserRole.ADMIN))
                .map(User::email)
                .contains(ACTIVE_ADMIN_EMAIL);
    }

    @Test
    void findsAnActiveAdminByEmail() {
        assertThat(userRepository.findByEmailAndActiveTrueAndRole(ACTIVE_ADMIN_EMAIL, UserRole.ADMIN))
                .map(User::id)
                .contains(activeAdminId.toHexString());
    }

    @Test
    void doesNotFindInactiveCustomerUnflaggedOrUnknownUsersById() {
        for (String id : List.of(inactiveAdminId.toHexString(), customerId.toHexString(),
                adminWithoutActiveFlagId.toHexString(), new ObjectId().toHexString())) {
            assertThat(userRepository.findByIdAndActiveTrueAndRole(id, UserRole.ADMIN)).as(id).isEmpty();
        }
    }

    @Test
    void doesNotFindInactiveCustomerUnflaggedOrUnknownUsersByEmail() {
        for (String email : List.of(INACTIVE_ADMIN_EMAIL, CUSTOMER_EMAIL, ADMIN_WITHOUT_ACTIVE_FLAG_EMAIL,
                "unknown@example.test")) {
            assertThat(userRepository.findByEmailAndActiveTrueAndRole(email, UserRole.ADMIN)).as(email).isEmpty();
        }
    }

    @Test
    void roleIsPartOfTheQuery() {
        assertThat(userRepository.findByEmailAndActiveTrueAndRole(CUSTOMER_EMAIL, UserRole.CUSTOMER)).isPresent();
        assertThat(userRepository.findByEmailAndActiveTrueAndRole(ACTIVE_ADMIN_EMAIL, UserRole.CUSTOMER)).isEmpty();
    }
}
