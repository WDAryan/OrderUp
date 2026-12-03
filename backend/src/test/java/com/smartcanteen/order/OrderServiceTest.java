package com.smartcanteen.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import com.smartcanteen.mealsession.MealSession;
import com.smartcanteen.mealsession.MealSessionName;
import com.smartcanteen.menu.DailyMenu;
import com.smartcanteen.menu.DailyMenuRepository;
import com.smartcanteen.menu.FoodItem;
import com.smartcanteen.menu.MenuItem;
import com.smartcanteen.menu.MenuItemRepository;
import com.smartcanteen.menu.MenuStatus;
import com.smartcanteen.user.User;
import com.smartcanteen.user.UserRepository;
import com.smartcanteen.user.UserRole;

class OrderServiceTest {

	private static final Instant NOW = Instant.parse("2026-12-02T10:00:00Z");
	private static final Long MENU_ID = 8L;
	private static final Long MENU_ITEM_ID = 13L;

	private final OrderRepository orderRepository = mock(OrderRepository.class);
	private final UserRepository userRepository = mock(UserRepository.class);
	private final DailyMenuRepository dailyMenuRepository = mock(DailyMenuRepository.class);
	private final MenuItemRepository menuItemRepository = mock(MenuItemRepository.class);
	private final PaymentRepository paymentRepository = mock(PaymentRepository.class);
	private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

	private OrderService orderService;
	private User student;
	private DailyMenu menu;
	private MenuItem menuItem;
	private FoodItem foodItem;

	@BeforeEach
	void setUp() {
		orderService = new OrderService(
				orderRepository, userRepository, dailyMenuRepository, menuItemRepository, paymentRepository, clock);
		student = new User("Test Student", "student@example.test", "hash", UserRole.STUDENT);
		menu = mock(DailyMenu.class);
		menuItem = mock(MenuItem.class);

		when(userRepository.findByEmailIgnoreCase(student.getEmail())).thenReturn(Optional.of(student));
		when(dailyMenuRepository.findByIdForOrder(MENU_ID)).thenReturn(Optional.of(menu));
		when(menu.getId()).thenReturn(MENU_ID);
		when(menu.getStatus()).thenReturn(MenuStatus.PUBLISHED);
		when(menu.getOrderingCutoffAt()).thenReturn(NOW.plusSeconds(60));
		when(menu.getMenuDate()).thenReturn(java.time.LocalDate.of(2026, 12, 2));
		MealSession session = mock(MealSession.class);
		when(session.getName()).thenReturn(MealSessionName.BREAKFAST);
		when(menu.getSession()).thenReturn(session);

		when(menuItem.getId()).thenReturn(MENU_ITEM_ID);
		when(menuItem.getMenu()).thenReturn(menu);
		when(menuItem.getPrice()).thenReturn(new BigDecimal("12.50"));
		when(menuItem.isAvailable()).thenReturn(true);
		foodItem = mock(FoodItem.class);
		when(foodItem.getName()).thenReturn("Idli");
		when(foodItem.isActive()).thenReturn(true);
		when(menuItem.getFoodItem()).thenReturn(foodItem);
		when(menuItemRepository.findAllByIdInForOrder(Set.of(MENU_ITEM_ID))).thenReturn(List.of(menuItem));
		when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));
	}

	@Test
	void createsPendingOrderUsingCurrentMenuPriceAndSnapshotTotal() {
		OrderResponse response = orderService.create(
				student.getEmail(),
				new CreateOrderRequest(MENU_ID, List.of(new CreateOrderItemRequest(MENU_ITEM_ID, 3))));

		assertEquals(OrderStatus.PENDING_PAYMENT, response.status());
		assertEquals(new BigDecimal("37.50"), response.totalAmount());
		assertEquals(3, response.items().getFirst().quantity());
		assertEquals(new BigDecimal("12.50"), response.items().getFirst().unitPrice());
	}

	@Test
	void rejectsOrderAtOrAfterTheOrderingCutoff() {
		when(menu.getOrderingCutoffAt()).thenReturn(NOW);

		assertThrows(OrderConflictException.class, () -> orderService.create(
				student.getEmail(),
				new CreateOrderRequest(MENU_ID, List.of(new CreateOrderItemRequest(MENU_ITEM_ID, 1)))));
		verify(orderRepository, never()).save(any(Order.class));
	}

	@Test
	void rejectsUnavailableItems() {
		when(menuItem.isAvailable()).thenReturn(false);

		assertThrows(OrderConflictException.class, () -> orderService.create(
				student.getEmail(),
				new CreateOrderRequest(MENU_ID, List.of(new CreateOrderItemRequest(MENU_ITEM_ID, 1)))));
		verify(orderRepository, never()).save(any(Order.class));
	}

	@Test
	void rejectsCatalogItemsThatWereDeactivatedAfterPublishing() {
		when(foodItem.isActive()).thenReturn(false);

		assertThrows(OrderConflictException.class, () -> orderService.create(
				student.getEmail(),
				new CreateOrderRequest(MENU_ID, List.of(new CreateOrderItemRequest(MENU_ITEM_ID, 1)))));
		verify(orderRepository, never()).save(any(Order.class));
	}

	@Test
	void rejectsDuplicateItemsAndPrivilegedRoles() {
		CreateOrderRequest duplicateItems = new CreateOrderRequest(
				MENU_ID,
				List.of(
						new CreateOrderItemRequest(MENU_ITEM_ID, 1),
						new CreateOrderItemRequest(MENU_ITEM_ID, 2)));
		assertThrows(OrderConflictException.class, () -> orderService.create(student.getEmail(), duplicateItems));

		User admin = new User("Admin", "admin@example.test", "hash", UserRole.CANTEEN_ADMIN);
		when(userRepository.findByEmailIgnoreCase(admin.getEmail())).thenReturn(Optional.of(admin));
		assertThrows(AccessDeniedException.class, () -> orderService.create(
				admin.getEmail(),
				new CreateOrderRequest(MENU_ID, List.of(new CreateOrderItemRequest(MENU_ITEM_ID, 1)))));
	}

	@Test
	void rejectsTotalsThatExceedDatabasePrecision() {
		when(menuItem.getPrice()).thenReturn(new BigDecimal("99999999.99"));

		assertThrows(OrderConflictException.class, () -> orderService.create(
				student.getEmail(),
				new CreateOrderRequest(MENU_ID, List.of(new CreateOrderItemRequest(MENU_ITEM_ID, 2)))));
		verify(orderRepository, never()).save(any(Order.class));
	}

	@Test
	void confirmsOnlyAfterRecordingOfflinePayment() {
		Order order = new Order(student, menu, new BigDecimal("37.50"));
		when(orderRepository.findByIdForUpdate(22L)).thenReturn(Optional.of(order));

		OrderResponse response = orderService.confirmOfflinePayment(22L);

		assertEquals(OrderStatus.CONFIRMED, response.status());
		verify(paymentRepository).save(any(Payment.class));
		verify(orderRepository).save(order);
	}

	@Test
	void doesNotRecordPaymentForAnAlreadyConfirmedOrder() {
		Order order = new Order(student, menu, new BigDecimal("37.50"));
		order.confirm();
		when(orderRepository.findByIdForUpdate(22L)).thenReturn(Optional.of(order));

		assertThrows(OrderConflictException.class, () -> orderService.confirmOfflinePayment(22L));

		verify(paymentRepository, never()).save(any(Payment.class));
	}

	@Test
	void loadsAdministrationOrdersWithTheRequestedFilters() {
		java.time.LocalDate date = java.time.LocalDate.of(2026, 12, 2);
		when(orderRepository.findAllForAdministration(date, MealSessionName.LUNCH, OrderStatus.READY))
				.thenReturn(List.of());

		assertEquals(List.of(), orderService.getOrdersForAdministration(
				date, MealSessionName.LUNCH, OrderStatus.READY));

		verify(orderRepository).findAllForAdministration(date, MealSessionName.LUNCH, OrderStatus.READY);
	}
}
