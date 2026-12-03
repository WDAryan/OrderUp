package com.smartcanteen.order;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateOrderItemRequest(
		@NotNull @Positive Long menuItemId,
		@Positive int quantity) {
}
