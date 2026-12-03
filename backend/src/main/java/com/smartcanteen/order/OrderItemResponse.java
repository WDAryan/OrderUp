package com.smartcanteen.order;

import java.math.BigDecimal;

public record OrderItemResponse(
		Long menuItemId,
		String name,
		int quantity,
		BigDecimal unitPrice,
		BigDecimal lineTotal) {

	static OrderItemResponse from(OrderItem item) {
		BigDecimal lineTotal = item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
		return new OrderItemResponse(
				item.getMenuItem().getId(),
				item.getMenuItem().getFoodItem().getName(),
				item.getQuantity(),
				item.getUnitPrice(),
				lineTotal);
	}
}
