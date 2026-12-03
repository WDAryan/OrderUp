package com.smartcanteen.demand;

import java.time.ZoneId;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.smartcanteen.mealsession.MealSessionName;
import com.smartcanteen.order.Order;
import com.smartcanteen.order.OrderConflictException;
import com.smartcanteen.order.OrderNotFoundException;
import com.smartcanteen.order.OrderRepository;
import com.smartcanteen.order.OrderResponse;
import com.smartcanteen.order.OrderStatus;

@Service
public class KitchenService {

	private static final ZoneId BUSINESS_TIME_ZONE = ZoneId.of("Asia/Kolkata");
	private static final List<OrderStatus> ACTIVE_STATUSES = List.of(
			OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY);

	private final OrderRepository orderRepository;

	public KitchenService(OrderRepository orderRepository) {
		this.orderRepository = orderRepository;
	}

	@Transactional(readOnly = true)
	public List<OrderResponse> getOrders(LocalDate date, MealSessionName session) {
		return orderRepository
				.findAllByMenu_MenuDateAndMenu_Session_NameAndStatusInOrderByCreatedAtAsc(
						date, session, ACTIVE_STATUSES)
				.stream()
				.map(order -> OrderResponse.from(order, BUSINESS_TIME_ZONE))
				.toList();
	}

	@Transactional
	public OrderResponse updateStatus(Long orderId, OrderStatus targetStatus) {
		Order order = orderRepository.findByIdForUpdate(orderId)
				.orElseThrow(() -> new OrderNotFoundException("Order " + orderId + " was not found."));
		if (targetStatus == OrderStatus.PREPARING) {
			order.startPreparing();
		}
		else if (targetStatus == OrderStatus.READY) {
			order.markReady();
		}
		else {
			throw new OrderConflictException("Kitchen staff can only mark orders PREPARING or READY.");
		}
		return OrderResponse.from(orderRepository.save(order), BUSINESS_TIME_ZONE);
	}
}
