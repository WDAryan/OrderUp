package com.smartcanteen.demand;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.smartcanteen.mealsession.MealSessionName;
import com.smartcanteen.menu.DailyMenu;
import com.smartcanteen.menu.DailyMenuRepository;
import com.smartcanteen.menu.MenuStatus;
import com.smartcanteen.order.OrderItemRepository;
import com.smartcanteen.order.OrderRepository;
import com.smartcanteen.order.OrderStatus;

@Service
public class DemandService {

	private static final List<OrderStatus> INCLUDED_STATUSES = List.of(
			OrderStatus.CONFIRMED,
			OrderStatus.PREPARING,
			OrderStatus.READY,
			OrderStatus.COLLECTED);
	private static final List<MenuStatus> REPORTABLE_MENU_STATUSES = List.of(
			MenuStatus.PUBLISHED,
			MenuStatus.CLOSED,
			MenuStatus.COMPLETED);

	private final DailyMenuRepository dailyMenuRepository;
	private final OrderRepository orderRepository;
	private final OrderItemRepository orderItemRepository;
	private final Clock clock;

	public DemandService(
			DailyMenuRepository dailyMenuRepository,
			OrderRepository orderRepository,
			OrderItemRepository orderItemRepository,
			Clock clock) {
		this.dailyMenuRepository = dailyMenuRepository;
		this.orderRepository = orderRepository;
		this.orderItemRepository = orderItemRepository;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public DemandResponse getDemand(LocalDate date, MealSessionName session) {
		DailyMenu menu = dailyMenuRepository
				.findByMenuDateAndSession_NameAndStatusIn(date, session, REPORTABLE_MENU_STATUSES)
				.orElseThrow(() -> new DemandNotReadyException("No published menu exists for this date and session."));
		if (clock.instant().isBefore(menu.getSettlementDeadlineAt())) {
			throw new DemandNotReadyException("Final demand is available after the five-minute settlement window.");
		}

		List<DemandItemResponse> items = orderItemRepository.findDemand(date, session, INCLUDED_STATUSES)
				.stream()
				.map(DemandItemResponse::from)
				.toList();
		long confirmedOrderCount = orderRepository
				.countByMenu_MenuDateAndMenu_Session_NameAndStatusIn(date, session, INCLUDED_STATUSES);
		return new DemandResponse(date, session, clock.instant(), confirmedOrderCount, items);
	}
}
