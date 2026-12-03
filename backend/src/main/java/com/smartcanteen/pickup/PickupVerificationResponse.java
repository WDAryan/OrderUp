package com.smartcanteen.pickup;

import java.time.Instant;

import com.smartcanteen.order.OrderStatus;

public record PickupVerificationResponse(
		Long orderId,
		String customerName,
		OrderStatus status,
		Instant collectedAt,
		String verifiedBy) {
}
