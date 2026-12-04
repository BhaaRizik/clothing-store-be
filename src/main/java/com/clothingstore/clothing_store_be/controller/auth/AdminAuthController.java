package com.clothingstore.clothing_store_be.controller.auth;

import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import com.clothingstore.clothing_store_be.dto.auth.AdminLoginRequest;
import com.clothingstore.clothing_store_be.dto.auth.AdminLoginResponse;
import com.clothingstore.clothing_store_be.service.auth.AdminAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping(SecurityConstants.AUTH_PATH)
@Tag(name = "Authentication", description = "Administrator sign-in")
public class AdminAuthController {

    private final AdminAuthService adminAuthService;

    @PostMapping(SecurityConstants.ADMIN_LOGIN_PATH)
    @Operation(summary = "Sign in as an administrator",
            description = "Returns a bearer access token for the /api/v1/admin endpoints.")
    @ApiResponse(responseCode = "200", description = "Signed in")
    @ApiResponse(responseCode = "400", description = "VALIDATION_ERROR: missing or malformed email or password",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401",
            description = "INVALID_CREDENTIALS: the same response for an unknown email, a wrong password, "
                    + "an inactive account or an account that is not an administrator",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429",
            description = "TOO_MANY_LOGIN_ATTEMPTS: too many failed attempts for this email; "
                    + "retry after retryAfterSeconds",
            headers = @Header(name = HttpHeaders.RETRY_AFTER, description = "Seconds until a new attempt is allowed",
                    schema = @Schema(type = "integer")),
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public AdminLoginResponse loginAdmin(@Valid @RequestBody AdminLoginRequest loginRequest) {
        return adminAuthService.loginAdmin(loginRequest);
    }
}
