package com.restaurant.booking.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertTrue;

class CreateOrderRequestValidationTest {

    @Test
    void acceptsReservationTimeThatIsSlightlyInThePast() {
        try (var validatorFactory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = validatorFactory.getValidator();
            CreateOrderRequest request = CreateOrderRequest.builder()
                    .tableId(1L)
                    .reservationTime(Instant.now().minusSeconds(1))
                    .partySize(2)
                    .customerEmail("customer@example.com")
                    .build();

            assertTrue(validator.validate(request).isEmpty());
        }
    }
}
