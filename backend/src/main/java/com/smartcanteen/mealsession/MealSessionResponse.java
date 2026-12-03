package com.smartcanteen.mealsession;

import java.time.LocalTime;

public record MealSessionResponse(
		Long id,
		MealSessionName name,
		LocalTime defaultStartTime,
		LocalTime defaultEndTime,
		boolean active) {

	static MealSessionResponse from(MealSession mealSession) {
		return new MealSessionResponse(
				mealSession.getId(),
				mealSession.getName(),
				mealSession.getDefaultStartTime(),
				mealSession.getDefaultEndTime(),
				mealSession.isActive());
	}
}
