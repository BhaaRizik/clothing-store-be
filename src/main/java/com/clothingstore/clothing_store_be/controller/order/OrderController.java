package com.clothingstore.clothing_store_be.controller.order;

import com.clothingstore.clothing_store_be.constants.LocalizationConstants;
import com.clothingstore.clothing_store_be.constants.OrderConstants;
import com.clothingstore.clothing_store_be.dto.order.OrderResponse;
import com.clothingstore.clothing_store_be.service.order.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;

@RestController
@RequiredArgsConstructor
@RequestMapping(OrderConstants.ORDERS_PATH)
@Tag(name = "Orders", description = "Guest order confirmation protected by the X-Order-Token header")
public class OrderController {

    private final OrderService orderService;

    @GetMapping(OrderConstants.ORDER_PATH)
    @Operation(summary = "Get a paid order",
            description = "Item names come from the snapshot taken at purchase time, in the requested language.")
    @ApiResponse(responseCode = "200", description = "Order")
    @ApiResponse(responseCode = "400", description = "VALIDATION_ERROR: missing X-Order-Token header",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "ORDER_NOT_FOUND: unknown order number or wrong token",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @Parameter(in = ParameterIn.HEADER, name = HttpHeaders.ACCEPT_LANGUAGE,
            description = LocalizationConstants.ACCEPT_LANGUAGE_DESCRIPTION,
            schema = @Schema(type = "string", example = LocalizationConstants.ACCEPT_LANGUAGE_EXAMPLE))
    public ResponseEntity<OrderResponse> getOrder(
            @Parameter(description = "Order number, for example CS-20261204-K7M2QX") @PathVariable String orderNumber,
            @Parameter(description = "orderAccessToken returned by the payment status endpoint")
            @RequestHeader(OrderConstants.ORDER_TOKEN_HEADER) String orderToken,
            Locale locale) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(orderService.getOrder(orderNumber, orderToken, locale));
    }
}
