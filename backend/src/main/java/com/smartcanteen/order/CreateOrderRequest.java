package com.smartcanteen.order;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateOrderRequest(
		@NotNull @Positive Long menuId,
		@NotEmpty List<@Valid CreateOrderItemRequest> items) {
}
