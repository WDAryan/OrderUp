package com.smartcanteen.pickup;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class PickupController {

	private final PickupService pickupService;

	public PickupController(PickupService pickupService) {
		this.pickupService = pickupService;
	}

	@PostMapping("/orders/{orderId}/pickup-token")
	@PreAuthorize("hasAnyRole('STUDENT', 'STAFF')")
	public PickupTokenResponse issueToken(
			@AuthenticationPrincipal UserDetails user,
			@PathVariable Long orderId) {
		return pickupService.issueToken(user.getUsername(), orderId);
	}

	@PostMapping("/pickup/verify")
	@PreAuthorize("hasAnyRole('PICKUP_STAFF', 'CANTEEN_ADMIN')")
	public PickupVerificationResponse verify(
			@AuthenticationPrincipal UserDetails user,
			@Valid @RequestBody PickupVerificationRequest request) {
		return pickupService.verify(user.getUsername(), request);
	}
}
