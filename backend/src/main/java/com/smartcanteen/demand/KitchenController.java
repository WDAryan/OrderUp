package com.smartcanteen.demand;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.smartcanteen.mealsession.MealSessionName;
import com.smartcanteen.order.OrderResponse;
import com.smartcanteen.order.UpdateOrderStatusRequest;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/kitchen")
public class KitchenController {

	private final KitchenService kitchenService;

	public KitchenController(KitchenService kitchenService) {
		this.kitchenService = kitchenService;
	}

	@GetMapping("/orders")
	@PreAuthorize("hasAnyRole('KITCHEN_STAFF', 'CANTEEN_ADMIN')")
	public List<OrderResponse> getOrders(
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
			@RequestParam MealSessionName session) {
		return kitchenService.getOrders(date, session);
	}

	@PatchMapping("/orders/{orderId}/status")
	@PreAuthorize("hasAnyRole('KITCHEN_STAFF', 'CANTEEN_ADMIN')")
	public OrderResponse updateStatus(
			@PathVariable Long orderId,
			@Valid @RequestBody UpdateOrderStatusRequest request) {
		return kitchenService.updateStatus(orderId, request.status());
	}
}
