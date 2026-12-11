package com.clothingstore.clothing_store_be.config;

import com.clothingstore.clothing_store_be.model.auth.DummyPasswordHash;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordEncoderTest {

    private static final String HTPASSWD_2Y_HASH = "$2y$12$GReUchyf9FuxzrC7qH7boObryHqyqZFr8PXq27Kyib3.MPo9tWJHi";
    private static final String PBKDF2_PREFIX = "{pbkdf2@SpringSecurity_v5_8}";

    private final SecurityConfig securityConfig = new SecurityConfig();
    private final PasswordEncoder passwordEncoder = securityConfig.passwordEncoder();

    @Test
    void verifiesHtpasswd2yHashes() {
        assertThat(passwordEncoder.matches("local-admin-pass", HTPASSWD_2Y_HASH)).isTrue();
        assertThat(passwordEncoder.matches("wrong-password", HTPASSWD_2Y_HASH)).isFalse();
    }

    @Test
    void verifiesUnprefixed2aAnd2bAndBcryptPrefixedHashes() {
        String hash2a = new BCryptPasswordEncoder().encode("secret-password");
        String hash2b = "$2b$" + hash2a.substring(4);

        assertThat(hash2a).startsWith("$2a$");
        assertThat(passwordEncoder.matches("secret-password", hash2a)).isTrue();
        assertThat(passwordEncoder.matches("secret-password", hash2b)).isTrue();
        assertThat(passwordEncoder.matches("secret-password", "{bcrypt}" + hash2a)).isTrue();
        assertThat(passwordEncoder.matches("wrong-password", "{bcrypt}" + hash2a)).isFalse();
    }

    @Test
    void newHashesUsePbkdf2AndNeverContainThePassword() {
        String hash = passwordEncoder.encode("secret-password");

        assertThat(hash).startsWith(PBKDF2_PREFIX).doesNotContain("secret-password");
        assertThat(passwordEncoder.matches("secret-password", hash)).isTrue();
        assertThat(passwordEncoder.matches("wrong-password", hash)).isFalse();
        assertThat(passwordEncoder.encode("secret-password")).isNotEqualTo(hash);
    }

    @Test
    void passwordsLongerThan72BytesAreHashedAndVerifiedInFull() {
        String longAscii = "p".repeat(128);
        String hebrew = "סיסמה".repeat(12);

        for (String password : List.of(longAscii, hebrew)) {
            String hash = passwordEncoder.encode(password);
            assertThat(passwordEncoder.matches(password, hash)).isTrue();
            assertThat(passwordEncoder.matches(password.substring(0, password.length() - 1), hash)).isFalse();
        }
        assertThat(passwordEncoder.matches("p".repeat(127) + "q", passwordEncoder.encode(longAscii))).isFalse();
    }

    @Test
    void dummyHashUsesTheDefaultEncodingAndRejectsPasswords() {
        DummyPasswordHash dummyPasswordHash = securityConfig.dummyPasswordHash(passwordEncoder);
        DummyPasswordHash otherDummyPasswordHash = securityConfig.dummyPasswordHash(passwordEncoder);

        assertThat(dummyPasswordHash.passwordHash()).startsWith(PBKDF2_PREFIX)
                .isNotEqualTo(otherDummyPasswordHash.passwordHash());
        assertThat(passwordEncoder.matches("local-admin-pass", dummyPasswordHash.passwordHash())).isFalse();
        assertThat(passwordEncoder.matches("", dummyPasswordHash.passwordHash())).isFalse();
    }

    @Test
    void seededLocalAdminHashMatchesTheDocumentedDevPassword() throws Exception {
        String seed = Files.readString(Path.of("docker/mongo-init/seed.js"));
        Matcher hash = Pattern.compile("passwordHash: '([^']+)'").matcher(seed);

        assertThat(hash.find()).isTrue();
        assertThat(passwordEncoder.matches("local-admin-pass", hash.group(1))).isTrue();
    }
}
