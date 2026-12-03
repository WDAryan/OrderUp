package com.smartcanteen.mealsession;

import java.time.LocalTime;

import jakarta.validation.constraints.NotNull;

public record UpdateMealSessionTimingRequest(
		@NotNull LocalTime defaultStartTime,
		@NotNull LocalTime defaultEndTime) {
}
