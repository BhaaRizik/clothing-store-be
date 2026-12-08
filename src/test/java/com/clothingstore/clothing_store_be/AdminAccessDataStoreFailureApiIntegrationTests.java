package com.clothingstore.clothing_store_be;

import com.clothingstore.clothing_store_be.model.user.UserRole;
import com.clothingstore.clothing_store_be.repository.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.ADMIN_ROLE;
import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.PROBLEM_JSON;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(OutputCaptureExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class AdminAccessDataStoreFailureApiIntegrationTests {

    private static final String ADMIN_ID = "650000000000000000000049";
    private static final String FAILURE_DETAIL = "Timed out connecting to mongodb://db-user:db-secret@internal-host:27017";

    @LocalServerPort
    private int port;

    @Autowired
    private JwtEncoder jwtEncoder;

    @MockitoBean
    private UserRepository userRepository;

    private AdminApiTestFixtures fixtures;

    @BeforeEach
    void createFixtures() {
        when(userRepository.findByIdAndActiveTrueAndRole(anyString(), eq(UserRole.ADMIN)))
                .thenThrow(new DataAccessResourceFailureException(FAILURE_DETAIL));
        fixtures = new AdminApiTestFixtures(port, userRepository, jwtEncoder);
    }

    @Test
    void unreachableUserStoreFailsClosedWithAServerProblemWithoutInternals(CapturedOutput output) {
        String token = fixtures.validToken(ADMIN_ID, List.of(ADMIN_ROLE));

        CartApiTestResponse response = fixtures.getMeWithToken(token);

        assertThat(response.status()).isBetween(500, 599);
        assertThat(response.header("Content-Type")).startsWith(PROBLEM_JSON);
        assertThat(response.<Integer>read("$.status")).isEqualTo(response.status());
        assertThat(response.<String>read("$.code")).isNotBlank();
        assertThat(response.body()).doesNotContain("\"role\"", ADMIN_ID, "db-secret", "internal-host", "mongodb://",
                "DataAccessResourceFailureException", "java.", "at com.clothingstore", "trace");
        assertThat(output.getAll()).doesNotContain(token).doesNotContain(token.split("\\.")[2]);
    }
}
