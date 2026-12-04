package com.clothingstore.clothing_store_be.config;

import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordEncoderTest {

    private static final String HTPASSWD_2Y_HASH = "$2y$12$GReUchyf9FuxzrC7qH7boObryHqyqZFr8PXq27Kyib3.MPo9tWJHi";

    private final PasswordEncoder passwordEncoder = new SecurityConfig().passwordEncoder();

    @Test
    void verifiesHtpasswd2yHashes() {
        assertThat(passwordEncoder.matches("local-admin-pass", HTPASSWD_2Y_HASH)).isTrue();
        assertThat(passwordEncoder.matches("wrong-password", HTPASSWD_2Y_HASH)).isFalse();
    }

    @Test
    void verifies2aAnd2bHashes() {
        String hash2a = passwordEncoder.encode("secret-password");
        String hash2b = "$2b$" + hash2a.substring(4);

        assertThat(hash2a).startsWith("$2a$");
        assertThat(passwordEncoder.matches("secret-password", hash2a)).isTrue();
        assertThat(passwordEncoder.matches("secret-password", hash2b)).isTrue();
    }

    @Test
    void dummyHashIsAWellFormedBcryptHashThatRejectsPasswords() {
        assertThat(SecurityConstants.DUMMY_PASSWORD_HASH).startsWith("$2y$12$").hasSize(60);
        assertThat(passwordEncoder.matches("local-admin-pass", SecurityConstants.DUMMY_PASSWORD_HASH)).isFalse();
    }

    @Test
    void seededLocalAdminHashMatchesTheDocumentedDevPassword() throws Exception {
        String seed = Files.readString(Path.of("docker/mongo-init/seed.js"));
        Matcher hash = Pattern.compile("passwordHash: '([^']+)'").matcher(seed);

        assertThat(hash.find()).isTrue();
        assertThat(passwordEncoder.matches("local-admin-pass", hash.group(1))).isTrue();
    }
}
