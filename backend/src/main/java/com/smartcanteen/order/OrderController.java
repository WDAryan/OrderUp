package com.smartcanteen.order;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

	private final OrderService orderService;

	public OrderController(OrderService orderService) {
		this.orderService = orderService;
	}

	@PostMapping
	@PreAuthorize("hasAnyRole('STUDENT', 'STAFF')")
	public ResponseEntity<OrderResponse> create(
			@AuthenticationPrincipal UserDetails user,
			@Valid @RequestBody CreateOrderRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(orderService.create(user.getUsername(), request));
	}

	@PutMapping("/{orderId}")
	@PreAuthorize("hasAnyRole('STUDENT', 'STAFF')")
	public OrderResponse update(
			@AuthenticationPrincipal UserDetails user,
			@PathVariable Long orderId,
			@Valid @RequestBody CreateOrderRequest request) {
		return orderService.update(user.getUsername(), orderId, request);
	}

	@GetMapping("/my")
	@PreAuthorize("hasAnyRole('STUDENT', 'STAFF')")
	public List<OrderResponse> getMine(@AuthenticationPrincipal UserDetails user) {
		return orderService.getMine(user.getUsername());
	}

	@GetMapping("/{orderId}")
	@PreAuthorize("hasAnyRole('STUDENT', 'STAFF')")
	public OrderResponse getMine(
			@AuthenticationPrincipal UserDetails user,
			@PathVariable Long orderId) {
		return orderService.getMine(user.getUsername(), orderId);
	}

	@PostMapping("/{orderId}/cancel")
	@PreAuthorize("hasAnyRole('STUDENT', 'STAFF')")
	public OrderResponse cancel(
			@AuthenticationPrincipal UserDetails user,
			@PathVariable Long orderId) {
		return orderService.cancel(user.getUsername(), orderId);
	}
}
