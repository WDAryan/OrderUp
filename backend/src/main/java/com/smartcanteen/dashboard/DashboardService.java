package com.smartcanteen.dashboard;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.smartcanteen.mealsession.MealSessionName;
import com.smartcanteen.order.OrderItemRepository;
import com.smartcanteen.order.OrderRepository;
import com.smartcanteen.order.OrderStatus;

@Service
public class DashboardService {

	private static final List<OrderStatus> CONFIRMED_STATUSES = List.of(
			OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.COLLECTED);

	private final OrderRepository orderRepository;
	private final OrderItemRepository orderItemRepository;

	public DashboardService(OrderRepository orderRepository, OrderItemRepository orderItemRepository) {
		this.orderRepository = orderRepository;
		this.orderItemRepository = orderItemRepository;
	}

	@Transactional(readOnly = true)
	public DashboardResponse getDashboard(LocalDate date) {
		List<SessionDashboardSummary> sessions = java.util.Arrays.stream(MealSessionName.values())
				.map(session -> new SessionDashboardSummary(
						session,
						orderRepository.countByMenu_MenuDateAndMenu_Session_NameAndStatusIn(
								date, session, List.of(OrderStatus.values())),
						orderRepository.countByMenu_MenuDateAndMenu_Session_NameAndStatusIn(
								date, session, CONFIRMED_STATUSES),
						orderRepository.countByMenu_MenuDateAndMenu_Session_NameAndStatusIn(
								date, session, List.of(OrderStatus.COLLECTED))))
				.toList();

		return new DashboardResponse(
				date,
				orderRepository.countByMenu_MenuDate(date),
				orderRepository.countByMenu_MenuDateAndStatusIn(date, CONFIRMED_STATUSES),
				orderRepository.countByMenu_MenuDateAndStatus(date, OrderStatus.PENDING_PAYMENT),
				orderRepository.countByMenu_MenuDateAndStatusIn(date, List.of(OrderStatus.COLLECTED)),
				orderItemRepository.sumMealsByMenuDateAndOrderStatus(date, OrderStatus.COLLECTED),
				orderRepository.sumConfirmedRevenue(date, CONFIRMED_STATUSES),
				sessions);
	}
}
