package com.smartcanteen.dashboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.smartcanteen.mealsession.MealSessionName;
import com.smartcanteen.order.OrderItemRepository;
import com.smartcanteen.order.OrderRepository;
import com.smartcanteen.order.OrderStatus;

class DashboardServiceTest {

	private final OrderRepository orderRepository = mock(OrderRepository.class);
	private final OrderItemRepository orderItemRepository = mock(OrderItemRepository.class);
	private final DashboardService dashboardService = new DashboardService(orderRepository, orderItemRepository);

	@Test
	void reportsTotalsRevenueAndIndependentMealSessionCounts() {
		LocalDate date = LocalDate.of(2026, 12, 3);
		when(orderRepository.countByMenu_MenuDate(date)).thenReturn(6L);
		when(orderRepository.countByMenu_MenuDateAndStatusIn(date, List.of(
				OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.COLLECTED)))
				.thenReturn(4L);
		when(orderRepository.countByMenu_MenuDateAndStatus(date, OrderStatus.PENDING_PAYMENT)).thenReturn(2L);
		when(orderRepository.countByMenu_MenuDateAndStatus(date, OrderStatus.COLLECTED)).thenReturn(1L);
		when(orderItemRepository.sumMealsByMenuDateAndOrderStatus(date, OrderStatus.COLLECTED)).thenReturn(7L);
		when(orderRepository.sumConfirmedRevenue(date, List.of(
				OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.COLLECTED)))
				.thenReturn(new BigDecimal("125.00"));
		when(orderRepository.countByMenu_MenuDateAndMenu_Session_NameAndStatusIn(
				date, MealSessionName.BREAKFAST, List.of(OrderStatus.values()))).thenReturn(2L);
		when(orderRepository.countByMenu_MenuDateAndMenu_Session_NameAndStatusIn(
				date, MealSessionName.BREAKFAST, List.of(
						OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.COLLECTED)))
				.thenReturn(1L);
		when(orderRepository.countByMenu_MenuDateAndMenu_Session_NameAndStatusIn(
				date, MealSessionName.BREAKFAST, List.of(OrderStatus.COLLECTED))).thenReturn(1L);

		DashboardResponse response = dashboardService.getDashboard(date);

		assertEquals(6L, response.totalOrders());
		assertEquals(4L, response.confirmedOrders());
		assertEquals(7L, response.mealsServed());
		assertEquals(new BigDecimal("125.00"), response.confirmedRevenue());
		assertEquals(3, response.sessions().size());
		assertEquals(2L, response.sessions().getFirst().totalOrders());
	}
}
