package com.smartcanteen.order;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.smartcanteen.mealsession.MealSessionName;

@RestController
@RequestMapping("/api/admin/orders")
@PreAuthorize("hasRole('CANTEEN_ADMIN')")
public class AdminOrderController {

	private final OrderService orderService;

	public AdminOrderController(OrderService orderService) {
		this.orderService = orderService;
	}

	@GetMapping("/pending-payment")
	public List<AdminOrderResponse> getPendingPaymentOrders() {
		return orderService.getPendingPaymentOrders();
	}

	@GetMapping
	public List<AdminOrderResponse> getOrders(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
			@RequestParam(required = false) MealSessionName session,
			@RequestParam(required = false) OrderStatus status) {
		return orderService.getOrdersForAdministration(date, session, status);
	}

	@PostMapping("/{orderId}/confirm-offline-payment")
	public OrderResponse confirmOfflinePayment(@PathVariable Long orderId) {
		return orderService.confirmOfflinePayment(orderId);
	}
}
