package com.smartcanteen.dashboard;

import com.smartcanteen.mealsession.MealSessionName;

public record SessionDashboardSummary(
		MealSessionName session,
		long totalOrders,
		long confirmedOrders,
		long collectedOrders) {
}
