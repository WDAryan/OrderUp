package com.smartcanteen.demand;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import com.smartcanteen.mealsession.MealSessionName;

public record DemandResponse(
		LocalDate date,
		MealSessionName session,
		Instant generatedAt,
		long confirmedOrderCount,
		List<DemandItemResponse> items) {
}
