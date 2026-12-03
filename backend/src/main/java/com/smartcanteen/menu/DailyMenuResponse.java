package com.smartcanteen.menu;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

import com.smartcanteen.mealsession.MealSessionName;

public record DailyMenuResponse(
		Long id,
		java.time.LocalDate menuDate,
		MealSessionName session,
		OffsetDateTime serviceStartAt,
		OffsetDateTime orderingCutoffAt,
		OffsetDateTime settlementDeadlineAt,
		MenuStatus status,
		List<MenuItemResponse> items) {

	static DailyMenuResponse from(DailyMenu menu, ZoneId businessTimeZone) {
		return new DailyMenuResponse(
				menu.getId(),
				menu.getMenuDate(),
				menu.getSession().getName(),
				menu.getServiceStartAt().atZone(businessTimeZone).toOffsetDateTime(),
				menu.getOrderingCutoffAt().atZone(businessTimeZone).toOffsetDateTime(),
				menu.getSettlementDeadlineAt().atZone(businessTimeZone).toOffsetDateTime(),
				menu.getStatus(),
				menu.getItems().stream().map(MenuItemResponse::from).toList());
	}
}
