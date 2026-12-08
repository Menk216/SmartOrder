package com.restaurant.booking.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record AppendOrderItemsRequest(
        @NotEmpty(message = "Vui lòng chọn ít nhất một món.")
        List<@NotNull @Valid CreateOrderItemRequest> items
) {}
