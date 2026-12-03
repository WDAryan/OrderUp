package com.smartcanteen.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.smartcanteen.mealsession.MealSession;
import com.smartcanteen.mealsession.MealSessionName;
import com.smartcanteen.mealsession.MealSessionRepository;

class DailyMenuServiceTest {

	private static final ZoneId BUSINESS_TIME_ZONE = ZoneId.of("Asia/Kolkata");

	private final DailyMenuRepository dailyMenuRepository = mock(DailyMenuRepository.class);
	private final MealSessionRepository mealSessionRepository = mock(MealSessionRepository.class);
	private final FoodItemRepository foodItemRepository = mock(FoodItemRepository.class);
	private final MenuItemRepository menuItemRepository = mock(MenuItemRepository.class);
	private final DailyMenuService dailyMenuService = new DailyMenuService(
			dailyMenuRepository,
			mealSessionRepository,
			foodItemRepository,
			menuItemRepository,
			Clock.fixed(Instant.parse("2026-12-02T00:00:00Z"), java.time.ZoneOffset.UTC));

	@Test
	void createsDraftMenuWithCutoffAndSettlementTimesDerivedInBusinessZone() {
		LocalDate menuDate = LocalDate.of(2026, 12, 3);
		MealSession breakfast = new MealSession(MealSessionName.BREAKFAST);
		breakfast.updateDefaultTimes(LocalTime.of(8, 0), LocalTime.of(10, 0));
		when(mealSessionRepository.findByName(MealSessionName.BREAKFAST)).thenReturn(Optional.of(breakfast));
		when(dailyMenuRepository.existsByMenuDateAndSession_Id(menuDate, null)).thenReturn(false);
		when(dailyMenuRepository.save(any(DailyMenu.class))).thenAnswer(invocation -> invocation.getArgument(0));

		DailyMenuResponse response = dailyMenuService.create(
				new CreateDailyMenuRequest(menuDate, MealSessionName.BREAKFAST, null));

		OffsetDateTime serviceStart = menuDate.atTime(8, 0).atZone(BUSINESS_TIME_ZONE).toOffsetDateTime();
		assertEquals(MenuStatus.DRAFT, response.status());
		assertEquals(serviceStart, response.serviceStartAt());
		assertEquals(serviceStart.minusHours(2), response.orderingCutoffAt());
		assertEquals(serviceStart.minusHours(2).plusMinutes(5), response.settlementDeadlineAt());
	}

	@Test
	void usesPerMenuStartTimeOverrideInsteadOfSessionDefault() {
		LocalDate menuDate = LocalDate.of(2026, 12, 3);
		MealSession lunch = new MealSession(MealSessionName.LUNCH);
		lunch.updateDefaultTimes(LocalTime.of(12, 0), LocalTime.of(14, 0));
		when(mealSessionRepository.findByName(MealSessionName.LUNCH)).thenReturn(Optional.of(lunch));
		when(dailyMenuRepository.existsByMenuDateAndSession_Id(menuDate, null)).thenReturn(false);
		when(dailyMenuRepository.save(any(DailyMenu.class))).thenAnswer(invocation -> invocation.getArgument(0));

		DailyMenuResponse response = dailyMenuService.create(
				new CreateDailyMenuRequest(menuDate, MealSessionName.LUNCH, LocalTime.of(12, 30)));

		assertEquals(
				menuDate.atTime(12, 30).atZone(BUSINESS_TIME_ZONE).toOffsetDateTime(),
				response.serviceStartAt());
	}

	@Test
	void rejectsMenuCreationWhenSessionHasNoDefaultTimeOrOverride() {
		LocalDate menuDate = LocalDate.of(2026, 12, 3);
		MealSession dinner = new MealSession(MealSessionName.DINNER);
		when(mealSessionRepository.findByName(MealSessionName.DINNER)).thenReturn(Optional.of(dinner));
		when(dailyMenuRepository.existsByMenuDateAndSession_Id(menuDate, null)).thenReturn(false);

		assertThrows(MenuConflictException.class, () -> dailyMenuService.create(
				new CreateDailyMenuRequest(menuDate, MealSessionName.DINNER, null)));
	}

	@Test
	void refusesToPublishAnEmptyMenu() {
		DailyMenu menu = newDraftMenu();
		when(dailyMenuRepository.findById(1L)).thenReturn(Optional.of(menu));

		assertThrows(MenuConflictException.class, () -> dailyMenuService.publish(1L));
	}

	@Test
	void publishesDraftWhenItHasAnAvailableItem() {
		DailyMenu menu = newDraftMenu();
		menu.addItem(new MenuItem(new FoodItem("Idli", null), new BigDecimal("25.00")));
		when(dailyMenuRepository.findById(1L)).thenReturn(Optional.of(menu));
		when(dailyMenuRepository.save(menu)).thenReturn(menu);

		DailyMenuResponse response = dailyMenuService.publish(1L);

		assertEquals(MenuStatus.PUBLISHED, response.status());
		assertEquals(1, response.items().size());
		verify(dailyMenuRepository).save(menu);
	}

	private DailyMenu newDraftMenu() {
		MealSession session = new MealSession(MealSessionName.BREAKFAST);
		Instant serviceStart = Instant.parse("2026-12-03T02:30:00Z");
		return new DailyMenu(
				session,
				LocalDate.of(2026, 12, 3),
				serviceStart,
				serviceStart.minusSeconds(7200),
				serviceStart.minusSeconds(6900));
	}
}
