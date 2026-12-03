package com.smartcanteen.pickup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.smartcanteen.mealsession.MealSession;
import com.smartcanteen.mealsession.MealSessionName;
import com.smartcanteen.menu.DailyMenu;
import com.smartcanteen.order.Order;
import com.smartcanteen.order.OrderRepository;
import com.smartcanteen.order.OrderStatus;
import com.smartcanteen.user.User;
import com.smartcanteen.user.UserRepository;
import com.smartcanteen.user.UserRole;

class PickupServiceTest {

	private static final Long ORDER_ID = 25L;
	private static final Instant SERVICE_START = Instant.parse("2026-12-03T03:00:00Z");
	private static final Instant NOW = SERVICE_START.plusSeconds(1800);

	private final PickupRecordRepository pickupRecordRepository = mock(PickupRecordRepository.class);
	private final OrderRepository orderRepository = mock(OrderRepository.class);
	private final UserRepository userRepository = mock(UserRepository.class);
	private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

	private PickupService pickupService;
	private User student;
	private User pickupStaff;
	private Order order;

	@BeforeEach
	void setUp() {
		pickupService = new PickupService(pickupRecordRepository, orderRepository, userRepository, clock);
		student = new User("Test Student", "student@example.test", "hash", UserRole.STUDENT);
		pickupStaff = new User("Pickup Staff", "pickup@example.test", "hash", UserRole.PICKUP_STAFF);
		MealSession session = new MealSession(MealSessionName.BREAKFAST);
		DailyMenu menu = new DailyMenu(
				session,
				LocalDate.of(2026, 12, 3),
				SERVICE_START,
				SERVICE_START.minusSeconds(7200),
				SERVICE_START.minusSeconds(6900));
		order = new Order(student, menu, new BigDecimal("25.00"));
		order.confirm();
		order.startPreparing();
		order.markReady();

		when(userRepository.findByEmailIgnoreCase(student.getEmail())).thenReturn(Optional.of(student));
		when(userRepository.findByEmailIgnoreCase(pickupStaff.getEmail())).thenReturn(Optional.of(pickupStaff));
		when(orderRepository.findByIdForUpdate(ORDER_ID)).thenReturn(Optional.of(order));
		when(orderRepository.findByIdAndUserIdForUpdate(ORDER_ID, null)).thenReturn(Optional.of(order));
		when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));
		when(pickupRecordRepository.findByOrderIdForUpdate(ORDER_ID)).thenReturn(Optional.empty());
		when(pickupRecordRepository.findByTokenHash(anyString())).thenReturn(Optional.empty());
		when(pickupRecordRepository.save(any(PickupRecord.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));
	}

	@Test
	void manualOrderIdCollectionMarksReadyOrderCollectedOnce() {
		PickupVerificationResponse response = pickupService.verify(
				pickupStaff.getEmail(), new PickupVerificationRequest(ORDER_ID, null));

		assertEquals(OrderStatus.COLLECTED, response.status());
		assertEquals("Test Student", response.customerName());
		assertEquals(NOW, response.collectedAt());
		assertEquals(OrderStatus.COLLECTED, order.getStatus());
		assertThrows(
				PickupConflictException.class,
				() -> pickupService.verify(pickupStaff.getEmail(), new PickupVerificationRequest(ORDER_ID, null)));
	}

	@Test
	void issuesStrongOneTimeTokenOnlyForConfirmedOrders() {
		PickupTokenResponse response = pickupService.issueToken(student.getEmail(), ORDER_ID);

		assertEquals(ORDER_ID, response.orderId());
		assertNotNull(response.token());
		assertEquals(43, response.token().length());
	}

	@Test
	void refusesPickupBeforeServiceStarts() {
		PickupService earlyService = new PickupService(
				pickupRecordRepository,
				orderRepository,
				userRepository,
				Clock.fixed(SERVICE_START.minusSeconds(1), ZoneOffset.UTC));

		assertThrows(
				PickupConflictException.class,
				() -> earlyService.verify(pickupStaff.getEmail(), new PickupVerificationRequest(ORDER_ID, null)));
	}
}
