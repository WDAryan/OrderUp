package com.smartcanteen.menu;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateFoodItemRequest(
		@NotBlank @Size(max = 120) String name,
		@Size(max = 2000) String description,
		@Size(max = 60) String category,
		@NotNull Boolean active) {
}
