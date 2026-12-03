package com.smartcanteen.order;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

import com.smartcanteen.mealsession.MealSessionName;

public record OrderResponse(
		Long id,
		Long menuId,
		java.time.LocalDate menuDate,
		MealSessionName session,
		BigDecimal totalAmount,
		OrderStatus status,
		OffsetDateTime orderingCutoffAt,
		OffsetDateTime createdAt,
		List<OrderItemResponse> items) {

	public static OrderResponse from(Order order, ZoneId businessTimeZone) {
		return new OrderResponse(
				order.getId(),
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
