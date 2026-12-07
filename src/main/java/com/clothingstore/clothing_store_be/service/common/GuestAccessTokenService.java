package com.clothingstore.clothing_store_be.service.common;

import com.clothingstore.clothing_store_be.constants.ErrorMessages;
import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

@Service
public class GuestAccessTokenService {

    private final SecureRandom secureRandom = new SecureRandom();

    public String generateAccessToken() {
        byte[] tokenBytes = new byte[SecurityConstants.GUEST_ACCESS_TOKEN_BYTES];
        secureRandom.nextBytes(tokenBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
    }

    public String hashAccessToken(String accessToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance(SecurityConstants.GUEST_ACCESS_TOKEN_HASH_ALGORITHM);
            return HexFormat.of().formatHex(digest.digest(accessToken.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(ErrorMessages.HASH_ALGORITHM_UNAVAILABLE, exception);
        }
    }

    public boolean matchesHash(String accessToken, String expectedHash) {
        return Optional.ofNullable(accessToken)
                .flatMap(token -> Optional.ofNullable(expectedHash)
                        .map(hash -> MessageDigest.isEqual(hashAccessToken(token).getBytes(StandardCharsets.UTF_8),
                                hash.getBytes(StandardCharsets.UTF_8))))
                .orElse(false);
    }
}
