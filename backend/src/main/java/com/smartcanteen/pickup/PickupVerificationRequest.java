package com.smartcanteen.pickup;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PickupVerificationRequest(
		@Positive Long orderId,
		@Size(min = 32, max = 64) String token) {
}
