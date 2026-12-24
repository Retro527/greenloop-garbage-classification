package com.greenloop.web;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class OrderRequestValidationTest {
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void validatesEstimatedWeightInsideEachOrderItem() {
        Dtos.CreateOrderRequest request = new Dtos.CreateOrderRequest(1L, LocalDate.now().plusDays(1),
                "14:00-18:00", null,
                List.of(new Dtos.OrderItemRequest(1L, new BigDecimal("-0.10"))));

        assertThat(propertyPaths(request)).contains("items[0].estimatedWeight");
    }

    @Test
    void validatesActualWeightInsideEachCompletionItem() {
        Dtos.CompleteOrderRequest request = new Dtos.CompleteOrderRequest(
                List.of(new Dtos.CompleteItem(1L, BigDecimal.ZERO)));

        assertThat(propertyPaths(request)).contains("items[0].actualWeight");
    }

    @Test
    void rejectsMissingOrOversizedCompletionItems() {
        Dtos.CompleteOrderRequest request = new Dtos.CompleteOrderRequest(List.of(
                new Dtos.CompleteItem(null, new BigDecimal("50.01"))));

        assertThat(propertyPaths(request)).contains("items[0].orderItemId", "items[0].actualWeight");
    }

    @Test
    void acceptsValidNestedOrderItems() {
        Dtos.CreateOrderRequest create = new Dtos.CreateOrderRequest(1L, LocalDate.now().plusDays(1),
                "09:00-12:00", "测试", List.of(new Dtos.OrderItemRequest(1L, new BigDecimal("0.50"))));
        Dtos.CompleteOrderRequest complete = new Dtos.CompleteOrderRequest(
                List.of(new Dtos.CompleteItem(1L, new BigDecimal("0.01"))));

        assertThat(validator.validate(create)).isEmpty();
        assertThat(validator.validate(complete)).isEmpty();
    }

    private Set<String> propertyPaths(Object request) {
        return validator.validate(request).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(java.util.stream.Collectors.toSet());
    }
}
