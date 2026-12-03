package com.smartcanteen.menu;

import java.time.LocalDate;
import java.time.LocalTime;

import com.smartcanteen.mealsession.MealSessionName;

import jakarta.validation.constraints.NotNull;

public record CreateDailyMenuRequest(
		@NotNull LocalDate menuDate,
		@NotNull MealSessionName session,
		LocalTime serviceStartTime) {
}
