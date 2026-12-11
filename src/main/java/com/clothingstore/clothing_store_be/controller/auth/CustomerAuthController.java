package com.clothingstore.clothing_store_be.controller.auth;

import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import com.clothingstore.clothing_store_be.dto.auth.CustomerAuthResponse;
import com.clothingstore.clothing_store_be.dto.auth.CustomerLoginRequest;
import com.clothingstore.clothing_store_be.dto.auth.CustomerRegistrationRequest;
import com.clothingstore.clothing_store_be.service.auth.CustomerAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping(SecurityConstants.AUTH_PATH)
@Tag(name = "Customer authentication", description = "Customer registration and sign-in")
public class CustomerAuthController {

    private final CustomerAuthService customerAuthService;

    @PostMapping(SecurityConstants.CUSTOMER_REGISTER_PATH)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a customer account",
            description = "Creates an active customer account and signs it in: the response carries a bearer access "
                    + "token for the /api/v1/account endpoints and for signed-in checkout.")
    @ApiResponse(responseCode = "201", description = "Registered and signed in")
    @ApiResponse(responseCode = "400",
            description = "VALIDATION_ERROR: missing or malformed fullName, email, password or phone; "
                    + "every invalid field is listed in errors",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409",
            description = "EMAIL_ALREADY_REGISTERED: an account with this email already exists (case-insensitive)",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public CustomerAuthResponse registerCustomer(@Valid @RequestBody CustomerRegistrationRequest registrationRequest) {
        return customerAuthService.registerCustomer(registrationRequest);
    }

    @PostMapping(SecurityConstants.CUSTOMER_LOGIN_PATH)
    @Operation(summary = "Sign in as a customer",
            description = "Returns a bearer access token for the /api/v1/account endpoints and for signed-in checkout.")
    @ApiResponse(responseCode = "200", description = "Signed in")
    @ApiResponse(responseCode = "400", description = "VALIDATION_ERROR: missing or malformed email or password",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401",
            description = "INVALID_CREDENTIALS: the same response for an unknown email, a wrong password, "
                    + "an inactive account or an account that is not a customer",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429",
            description = "TOO_MANY_LOGIN_ATTEMPTS: too many failed attempts for this email; "
                    + "retry after retryAfterSeconds",
            headers = @Header(name = HttpHeaders.RETRY_AFTER, description = "Seconds until a new attempt is allowed",
                    schema = @Schema(type = "integer")),
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public CustomerAuthResponse loginCustomer(@Valid @RequestBody CustomerLoginRequest loginRequest) {
        return customerAuthService.loginCustomer(loginRequest);
    }
}
