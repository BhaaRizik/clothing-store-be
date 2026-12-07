package com.clothingstore.clothing_store_be.service.order;

import com.clothingstore.clothing_store_be.constants.OrderConstants;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
public class OrderNumberGenerator {

    private final Clock clock;
    private final SecureRandom secureRandom = new SecureRandom();

    public String generateOrderNumber() {
        String orderDate = DateTimeFormatter.ofPattern(OrderConstants.ORDER_NUMBER_DATE_PATTERN)
                .withZone(clock.getZone())
                .format(clock.instant());
        String randomSuffix = IntStream.range(0, OrderConstants.ORDER_NUMBER_RANDOM_LENGTH)
                .map(position -> OrderConstants.ORDER_NUMBER_ALPHABET.charAt(
                        secureRandom.nextInt(OrderConstants.ORDER_NUMBER_ALPHABET.length())))
                .mapToObj(Character::toString)
                .collect(Collectors.joining());
        return OrderConstants.ORDER_NUMBER_FORMAT.formatted(orderDate, randomSuffix);
    }
}
