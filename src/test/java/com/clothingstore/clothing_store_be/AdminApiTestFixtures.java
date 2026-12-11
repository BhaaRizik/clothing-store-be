package com.clothingstore.clothing_store_be;

import com.clothingstore.clothing_store_be.model.user.User;
import com.clothingstore.clothing_store_be.model.user.UserRole;
import com.clothingstore.clothing_store_be.repository.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
public class AdminApiTestFixtures {

    public static final String LOGIN_PATH = "/api/v1/auth/admin/login";
    public static final String ME_PATH = "/api/v1/admin/me";
    public static final String PROBLEM_JSON = "application/problem+json";
    public static final String ADMIN_PASSWORD = "correct-admin-password";
    public static final String WRONG_PASSWORD = "wrong-admin-password";
    public static final String ISSUER = "clothing-store-be";
    public static final String AUTHORIZATION = "Authorization";
    public static final String BEARER = "Bearer ";
    public static final String ADMIN_ROLE = "ADMIN";
    public static final String CUSTOMER_ROLE = "CUSTOMER";
    public static final int MAX_FAILED_ATTEMPTS = 5;

    private static final BCryptPasswordEncoder FAST_ENCODER = new BCryptPasswordEncoder(4);

    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final int port;
    private final UserRepository userRepository;
    private final JwtEncoder jwtEncoder;

    public String uniqueEmail() {
        return "admin-" + UUID.randomUUID() + "@example.test";
    }

    public User saveUser(String email, UserRole role, boolean active) {
        Instant now = Instant.now();
        return userRepository.save(new User(null, email, null, null, FAST_ENCODER.encode(ADMIN_PASSWORD), role, active, now, now));
    }

    public CartApiTestResponse login(String email, String password) {
        return send("POST", LOGIN_PATH, "application/json", loginBody(email, password));
    }

    public CartApiTestResponse getMe(String... headers) {
        return send("GET", ME_PATH, null, null, headers);
    }

    public CartApiTestResponse getMeWithToken(String token) {
        return getMe(AUTHORIZATION, BEARER + token);
    }

    public static String loginBody(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }

    public String encode(JwtClaimsSet claims) {
        return jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).type("JWT").build(), claims))
                .getTokenValue();
    }

    public JwtClaimsSet.Builder claims(String subject, List<String> roles) {
        return JwtClaimsSet.builder().issuer(ISSUER).subject(subject).issuedAt(nowInSeconds())
                .claim("email", "someone@example.test").claim("roles", roles);
    }

    public String tokenExpiringAt(String subject, List<String> roles, Instant expiresAt) {
        return encode(claims(subject, roles).expiresAt(expiresAt).build());
    }

    public String validToken(String subject, List<String> roles) {
        return tokenExpiringAt(subject, roles, nowInSeconds().plus(Duration.ofHours(1)));
    }

    public static Instant nowInSeconds() {
        return Instant.now().truncatedTo(ChronoUnit.SECONDS);
    }

    public CartApiTestResponse send(String method, String path, String contentType, String body, String... headerPairs) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .timeout(Duration.ofSeconds(20))
                .method(method, body == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body));
        if (contentType != null) {
            builder.header("Content-Type", contentType);
        }
        for (int index = 0; index < headerPairs.length; index += 2) {
            builder.header(headerPairs[index], headerPairs[index + 1]);
        }
        try {
            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            return new CartApiTestResponse(response.statusCode(), response.headers(), response.body());
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }
}
