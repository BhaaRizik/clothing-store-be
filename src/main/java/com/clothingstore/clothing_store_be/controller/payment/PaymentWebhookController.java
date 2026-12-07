package com.clothingstore.clothing_store_be.controller.payment;

import com.clothingstore.clothing_store_be.constants.PaymentConstants;
import com.clothingstore.clothing_store_be.service.payment.PaymentWebhookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping(PaymentConstants.PAYMENTS_PATH)
@Tag(name = "Payments", description = "Payment provider callbacks")
public class PaymentWebhookController {

    private final PaymentWebhookService paymentWebhookService;

    @PostMapping(PaymentConstants.WEBHOOKS_PATH)
    @Operation(summary = "Receive a payment provider webhook",
            description = "The active provider verifies the signature over the raw body. Duplicate and unknown "
                    + "events are acknowledged without effect.")
    @ApiResponse(responseCode = "200", description = "Event accepted")
    @ApiResponse(responseCode = "400", description = "VALIDATION_ERROR: missing body",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "INVALID_PAYMENT_SIGNATURE",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "500", description = "INTERNAL_ERROR: the event could not be applied; the provider should retry",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> receivePaymentWebhook(@RequestBody byte[] rawPayload,
            @RequestHeader Map<String, String> headers) {
        paymentWebhookService.handlePaymentWebhook(rawPayload, headers);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).build();
    }
}
