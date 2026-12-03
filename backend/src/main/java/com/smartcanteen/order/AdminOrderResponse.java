package com.smartcanteen.order;

import java.time.ZoneId;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.math.BigDecimal;
import java.util.List;

import com.smartcanteen.mealsession.MealSessionName;

public record AdminOrderResponse(
		Long id,
		String customerName,
		String customerEmail,
		Long menuId,
		LocalDate menuDate,
		MealSessionName session,
		BigDecimal totalAmount,
		OrderStatus status,
		OffsetDateTime orderingCutoffAt,
		OffsetDateTime createdAt,
		List<OrderItemResponse> items) {

	static AdminOrderResponse from(Order order, ZoneId businessTimeZone) {
		return new AdminOrderResponse(
				order.getId(),
				order.getUser().getName(),
				order.getUser().getEmail(),
				order.getMenu().getId(),
				order.getMenu().getMenuDate(),
				order.getMenu().getSession().getName(),
				order.getTotalAmount(),
				order.getStatus(),
				order.getMenu().getOrderingCutoffAt().atZone(businessTimeZone).toOffsetDateTime(),
				order.getCreatedAt() == null
						? null
						: order.getCreatedAt().atZone(businessTimeZone).toOffsetDateTime(),
				order.getItems().stream().map(OrderItemResponse::from).toList());
	}
}
