package com.smartcanteen.order;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.smartcanteen.menu.DailyMenu;
import com.smartcanteen.menu.DailyMenuRepository;
import com.smartcanteen.menu.MenuItem;
import com.smartcanteen.menu.MenuItemRepository;
import com.smartcanteen.menu.MenuStatus;
import com.smartcanteen.mealsession.MealSessionName;
import com.smartcanteen.user.User;
import com.smartcanteen.user.UserRepository;
import com.smartcanteen.user.UserRole;

@Service
public class OrderService {

	private static final ZoneId BUSINESS_TIME_ZONE = ZoneId.of("Asia/Kolkata");
	private static final BigDecimal MAX_ORDER_TOTAL = new BigDecimal("99999999.99");

	private final OrderRepository orderRepository;
	private final UserRepository userRepository;
	private final DailyMenuRepository dailyMenuRepository;
	private final MenuItemRepository menuItemRepository;
	private final PaymentRepository paymentRepository;
	private final Clock clock;

	public OrderService(
			OrderRepository orderRepository,
			UserRepository userRepository,
			DailyMenuRepository dailyMenuRepository,
			MenuItemRepository menuItemRepository,
			PaymentRepository paymentRepository,
			Clock clock) {
		this.orderRepository = orderRepository;
		this.userRepository = userRepository;
		this.dailyMenuRepository = dailyMenuRepository;
		this.menuItemRepository = menuItemRepository;
		this.paymentRepository = paymentRepository;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public List<AdminOrderResponse> getPendingPaymentOrders() {
		return orderRepository.findAllByStatusOrderByCreatedAtAsc(OrderStatus.PENDING_PAYMENT).stream()
				.map(order -> AdminOrderResponse.from(order, BUSINESS_TIME_ZONE))
				.toList();
	}

	@Transactional(readOnly = true)
	public List<AdminOrderResponse> getOrdersForAdministration(
			LocalDate date,
			MealSessionName session,
			OrderStatus status) {
		return orderRepository.findAllForAdministration(date, session, status).stream()
				.map(order -> AdminOrderResponse.from(order, BUSINESS_TIME_ZONE))
				.toList();
	}

	@Transactional
	public OrderResponse confirmOfflinePayment(Long orderId) {
		Order order = orderRepository.findByIdForUpdate(orderId)
				.orElseThrow(() -> new OrderNotFoundException("Order " + orderId + " was not found."));
		if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
			throw new OrderConflictException("Only orders awaiting payment can be confirmed.");
		}
		paymentRepository.save(new Payment(order, order.getTotalAmount(), clock.instant()));
		order.confirm();
		return toResponse(orderRepository.save(order));
	}

	@Transactional
	public OrderResponse create(String email, CreateOrderRequest request) {
		User owner = findOrderingUser(email);
		DailyMenu menu = findMenuForUpdate(request.menuId());
		ensureOrderable(menu, clock.instant());

		OrderComposition composition = compose(menu, request.items());
		Order order = new Order(owner, menu, composition.total());
		composition.items().forEach(order::addItem);
		return toResponse(orderRepository.save(order));
	}

	@Transactional
	public OrderResponse update(String email, Long orderId, CreateOrderRequest request) {
		User owner = findOrderingUser(email);
		Order order = orderRepository.findByIdAndUserIdForUpdate(orderId, owner.getId())
				.orElseThrow(() -> new OrderNotFoundException("Order " + orderId + " was not found."));
		ensureEditable(order);
		DailyMenu menu = findMenuForUpdate(order.getMenu().getId());
		ensureOrderable(menu, clock.instant());
		if (!menu.getId().equals(request.menuId())) {
			throw new OrderConflictException("An order cannot be moved to another menu.");
		}

		OrderComposition composition = compose(menu, request.items());
		order.replaceItems(composition.items(), composition.total());
		return toResponse(orderRepository.save(order));
	}

	@Transactional(readOnly = true)
	public List<OrderResponse> getMine(String email) {
		User owner = findOrderingUser(email);
		return orderRepository.findAllForUser(owner.getId()).stream()
				.map(this::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public OrderResponse getMine(String email, Long orderId) {
		User owner = findOrderingUser(email);
		Order order = orderRepository.findByIdForUser(orderId, owner.getId())
				.orElseThrow(() -> new OrderNotFoundException("Order " + orderId + " was not found."));
		return toResponse(order);
	}

	@Transactional
	public OrderResponse cancel(String email, Long orderId) {
		User owner = findOrderingUser(email);
		Order order = orderRepository.findByIdAndUserIdForUpdate(orderId, owner.getId())
				.orElseThrow(() -> new OrderNotFoundException("Order " + orderId + " was not found."));
		ensureEditable(order);
		ensureBeforeCutoff(order.getMenu(), clock.instant());
		order.cancel();
		return toResponse(orderRepository.save(order));
	}

	private User findOrderingUser(String email) {
		User owner = userRepository.findByEmailIgnoreCase(email)
				.orElseThrow(() -> new AccessDeniedException("The authenticated account is unavailable."));
		if (owner.getRole() != UserRole.STUDENT && owner.getRole() != UserRole.STAFF) {
			throw new AccessDeniedException("Only students and staff can place or manage orders.");
		}
		return owner;
	}

	private DailyMenu findMenuForUpdate(Long menuId) {
		return dailyMenuRepository.findByIdForOrder(menuId)
				.orElseThrow(() -> new OrderNotFoundException("Menu " + menuId + " was not found."));
	}

	private void ensureOrderable(DailyMenu menu, Instant now) {
		if (menu.getStatus() != MenuStatus.PUBLISHED) {
			throw new OrderConflictException("Orders can only be placed for a published menu.");
		}
		ensureBeforeCutoff(menu, now);
	}

	private void ensureBeforeCutoff(DailyMenu menu, Instant now) {
		if (!now.isBefore(menu.getOrderingCutoffAt())) {
			throw new OrderConflictException("The ordering cutoff for this meal has passed.");
		}
	}

	private void ensureEditable(Order order) {
		if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
			throw new OrderConflictException("Only orders awaiting payment can be edited or cancelled.");
		}
	}

	private OrderComposition compose(DailyMenu menu, List<CreateOrderItemRequest> requestedItems) {
		Set<Long> requestedIds = new HashSet<>();
		Map<Long, Integer> quantitiesById = new HashMap<>();
		for (CreateOrderItemRequest requestedItem : requestedItems) {
			if (!requestedIds.add(requestedItem.menuItemId())) {
				throw new OrderConflictException("Each menu item can appear only once in an order.");
			}
			quantitiesById.put(requestedItem.menuItemId(), requestedItem.quantity());
		}

		List<MenuItem> menuItems = menuItemRepository.findAllByIdInForOrder(requestedIds);
		if (menuItems.size() != requestedIds.size()) {
			throw new OrderConflictException("One or more selected menu items no longer exist.");
		}

		List<OrderItem> orderItems = new ArrayList<>();
		BigDecimal total = BigDecimal.ZERO.setScale(2);
		for (MenuItem menuItem : menuItems) {
			if (!menu.getId().equals(menuItem.getMenu().getId())) {
				throw new OrderConflictException("All order items must belong to the selected menu.");
			}
			if (!menuItem.isAvailable()) {
				throw new OrderConflictException(
						menuItem.getFoodItem().getName() + " is no longer available.");
			}
			if (!menuItem.getFoodItem().isActive()) {
				throw new OrderConflictException(
						menuItem.getFoodItem().getName() + " is no longer active in the food catalog.");
			}

			int quantity = quantitiesById.get(menuItem.getId());
			BigDecimal unitPrice = menuItem.getPrice();
			total = total.add(unitPrice.multiply(BigDecimal.valueOf(quantity)));
			if (total.compareTo(MAX_ORDER_TOTAL) > 0) {
				throw new OrderConflictException("The order total exceeds the supported amount.");
			}
			orderItems.add(new OrderItem(menuItem, quantity, unitPrice));
		}

		return new OrderComposition(orderItems, total);
	}

	private OrderResponse toResponse(Order order) {
		return OrderResponse.from(order, BUSINESS_TIME_ZONE);
	}

	private record OrderComposition(List<OrderItem> items, BigDecimal total) {
	}
}
