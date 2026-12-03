package com.smartcanteen.demand;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.smartcanteen.mealsession.MealSessionName;
import com.smartcanteen.menu.DailyMenu;
import com.smartcanteen.menu.DailyMenuRepository;
import com.smartcanteen.menu.MenuStatus;
import com.smartcanteen.order.OrderItemRepository;
import com.smartcanteen.order.OrderRepository;
import com.smartcanteen.order.OrderStatus;

class DemandServiceTest {

	private static final LocalDate DATE = LocalDate.of(2026, 12, 3);
	private static final Instant SETTLEMENT_DEADLINE = Instant.parse("2026-12-03T02:05:00Z");

	private final DailyMenuRepository dailyMenuRepository = mock(DailyMenuRepository.class);
	private final OrderRepository orderRepository = mock(OrderRepository.class);
	private final OrderItemRepository orderItemRepository = mock(OrderItemRepository.class);

	@Test
	void onlyReturnsFinalDemandAfterTheSettlementDeadline() {
		DailyMenu menu = mock(DailyMenu.class);
		when(dailyMenuRepository.findByMenuDateAndSession_NameAndStatusIn(
				DATE, MealSessionName.BREAKFAST, List.of(MenuStatus.PUBLISHED, MenuStatus.CLOSED, MenuStatus.COMPLETED)))
				.thenReturn(Optional.of(menu));
		when(menu.getSettlementDeadlineAt()).thenReturn(SETTLEMENT_DEADLINE);
		DemandService service = new DemandService(
				dailyMenuRepository,
				orderRepository,
				orderItemRepository,
				Clock.fixed(SETTLEMENT_DEADLINE.minusSeconds(1), ZoneOffset.UTC));

		assertThrows(
				DemandNotReadyException.class,
				() -> service.getDemand(DATE, MealSessionName.BREAKFAST));
		verify(orderItemRepository, never()).findDemand(
				DATE, MealSessionName.BREAKFAST, List.of(
						OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.COLLECTED));
	}

	@Test
	void aggregatesOnlyConfirmedNonCancelledDemandAfterGracePeriod() {
		DailyMenu menu = mock(DailyMenu.class);
		when(dailyMenuRepository.findByMenuDateAndSession_NameAndStatusIn(
				DATE, MealSessionName.LUNCH, List.of(MenuStatus.PUBLISHED, MenuStatus.CLOSED, MenuStatus.COMPLETED)))
				.thenReturn(Optional.of(menu));
		when(menu.getSettlementDeadlineAt()).thenReturn(SETTLEMENT_DEADLINE);
		when(orderItemRepository.findDemand(
				DATE,
				MealSessionName.LUNCH,
				List.of(OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.COLLECTED)))
				.thenReturn(List.of(new ItemDemandRow(7L, "Rice", 5L, new java.math.BigDecimal("100.00"))));
		when(orderRepository.countByMenu_MenuDateAndMenu_Session_NameAndStatusIn(
				DATE,
				MealSessionName.LUNCH,
				List.of(OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.COLLECTED)))
				.thenReturn(3L);
		DemandService service = new DemandService(
				dailyMenuRepository,
				orderRepository,
				orderItemRepository,
				Clock.fixed(SETTLEMENT_DEADLINE, ZoneOffset.UTC));

		DemandResponse response = service.getDemand(DATE, MealSessionName.LUNCH);

		assertEquals(3L, response.confirmedOrderCount());
		assertEquals(5L, response.items().getFirst().quantity());
		assertEquals("Rice", response.items().getFirst().name());
	}
}
