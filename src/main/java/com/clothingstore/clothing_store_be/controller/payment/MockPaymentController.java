package com.clothingstore.clothing_store_be.controller.payment;

import com.clothingstore.clothing_store_be.constants.PaymentConstants;
import com.clothingstore.clothing_store_be.dto.payment.CompleteMockPaymentRequest;
import com.clothingstore.clothing_store_be.dto.payment.MockPaymentCompletionResponse;
import com.clothingstore.clothing_store_be.dto.payment.MockPaymentResponse;
import com.clothingstore.clothing_store_be.service.payment.MockPaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.CacheControl;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping(PaymentConstants.PAYMENTS_PATH)
@ConditionalOnProperty(name = PaymentConstants.PROVIDER_PROPERTY, havingValue = PaymentConstants.MOCK_PROVIDER)
@Tag(name = "Mock payment provider", description = "Simulated provider page; available only when app.payment.provider=mock")
public class MockPaymentController {

    private final MockPaymentService mockPaymentService;

    @GetMapping(PaymentConstants.MOCK_PAYMENT_PATH)
    @Operation(summary = "Get a simulated provider payment")
    @ApiResponse(responseCode = "200", description = "Mock payment")
    @ApiResponse(responseCode = "404", description = "PAYMENT_NOT_FOUND",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<MockPaymentResponse> getMockPayment(
            @Parameter(description = "Provider payment id from the redirect URL") @PathVariable String providerPaymentId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(mockPaymentService.getMockPayment(providerPaymentId));
    }

    @PostMapping(PaymentConstants.MOCK_PAYMENT_COMPLETION_PATH)
    @Operation(summary = "Complete a simulated provider payment",
            description = "Signs a webhook event and delivers it through the same handling as "
                    + "POST /api/v1/payments/webhooks. Completing an already completed payment returns the same "
                    + "returnUrl without a second effect.")
    @ApiResponse(responseCode = "200", description = "Storefront return URL")
    @ApiResponse(responseCode = "400", description = "VALIDATION_ERROR: missing or invalid outcome",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "PAYMENT_NOT_FOUND",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "PAYMENT_EXPIRED",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<MockPaymentCompletionResponse> completeMockPayment(
            @Parameter(description = "Provider payment id from the redirect URL") @PathVariable String providerPaymentId,
            @Valid @RequestBody CompleteMockPaymentRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(mockPaymentService.completeMockPayment(providerPaymentId, request));
    }
}
