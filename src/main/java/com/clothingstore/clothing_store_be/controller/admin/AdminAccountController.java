package com.clothingstore.clothing_store_be.controller.admin;

import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import com.clothingstore.clothing_store_be.dto.admin.AdminProfileResponse;
import com.clothingstore.clothing_store_be.exception.auth.AuthenticationRequiredException;
import com.clothingstore.clothing_store_be.service.admin.AdminAccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping(SecurityConstants.ADMIN_PATH)
@PreAuthorize(SecurityConstants.HAS_ROLE_ADMIN)
@SecurityRequirement(name = SecurityConstants.BEARER_SECURITY_SCHEME)
@Tag(name = "Admin account", description = "The signed-in administrator")
public class AdminAccountController {

    private final AdminAccountService adminAccountService;

    @GetMapping(SecurityConstants.ADMIN_CURRENT_ACCOUNT_PATH)
    @Operation(summary = "Get the signed-in administrator")
    @ApiResponse(responseCode = "200", description = "The administrator the access token belongs to")
    @ApiResponse(responseCode = "401",
            description = "AUTHENTICATION_REQUIRED: missing, malformed, expired or invalid token, "
                    + "or the account no longer exists, is inactive or is not an administrator",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "ACCESS_DENIED: safety net only; tokens of accounts that are not active administrators get 401",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public AdminProfileResponse getCurrentAdmin(@AuthenticationPrincipal Jwt accessToken) {
        return adminAccountService.findCurrentAdmin(accessToken.getSubject())
                .orElseThrow(AuthenticationRequiredException::new);
    }
}
