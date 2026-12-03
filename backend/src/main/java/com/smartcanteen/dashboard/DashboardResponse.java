package com.smartcanteen.dashboard;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DashboardResponse(
		LocalDate date,
		long totalOrders,
		long confirmedOrders,
		long pendingPaymentOrders,
		long collectedOrders,
		long mealsServed,
		BigDecimal confirmedRevenue,
		List<SessionDashboardSummary> sessions) {
}
