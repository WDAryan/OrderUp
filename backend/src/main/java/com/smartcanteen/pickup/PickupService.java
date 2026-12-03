package com.smartcanteen.pickup;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.smartcanteen.order.Order;
import com.smartcanteen.order.OrderNotFoundException;
import com.smartcanteen.order.OrderRepository;
import com.smartcanteen.order.OrderStatus;
import com.smartcanteen.user.User;
import com.smartcanteen.user.UserRepository;
import com.smartcanteen.user.UserRole;

@Service
public class PickupService {

	private final PickupRecordRepository pickupRecordRepository;
	private final OrderRepository orderRepository;
	private final UserRepository userRepository;
	private final Clock clock;
	private final SecureRandom secureRandom = new SecureRandom();

	public PickupService(
			PickupRecordRepository pickupRecordRepository,
			OrderRepository orderRepository,
			UserRepository userRepository,
			Clock clock) {
		this.pickupRecordRepository = pickupRecordRepository;
		this.orderRepository = orderRepository;
		this.userRepository = userRepository;
		this.clock = clock;
	}

	@Transactional
	public PickupTokenResponse issueToken(String email, Long orderId) {
		User owner = userRepository.findByEmailIgnoreCase(email)
				.orElseThrow(() -> new AccessDeniedException("The authenticated account is unavailable."));
		if (owner.getRole() != UserRole.STUDENT && owner.getRole() != UserRole.STAFF) {
			throw new AccessDeniedException("Only students and staff can request a pickup token.");
		}
		Order order = orderRepository.findByIdAndUserIdForUpdate(orderId, owner.getId())
				.orElseThrow(() -> new OrderNotFoundException("Order " + orderId + " was not found."));
		if (!isPickupEligible(order.getStatus())) {
			throw new PickupConflictException("Pickup tokens are available after an order is confirmed.");
		}

		String token = createToken();
		String tokenHash = hashToken(token);
		PickupRecord record = pickupRecordRepository.findByOrderIdForUpdate(orderId)
				.map(existing -> {
					existing.rotateToken(tokenHash);
					return existing;
				})
				.orElseGet(() -> new PickupRecord(order, tokenHash));
		pickupRecordRepository.save(record);
		return new PickupTokenResponse(orderId, token);
	}

	@Transactional
	public PickupVerificationResponse verify(String email, PickupVerificationRequest request) {
		User pickupStaff = userRepository.findByEmailIgnoreCase(email)
				.orElseThrow(() -> new AccessDeniedException("The authenticated account is unavailable."));
		if (pickupStaff.getRole() != UserRole.PICKUP_STAFF && pickupStaff.getRole() != UserRole.CANTEEN_ADMIN) {
			throw new AccessDeniedException("Only pickup staff or an administrator can verify collection.");
		}
		if ((request.orderId() == null) == (request.token() == null)) {
			throw new PickupConflictException("Provide exactly one of orderId or token.");
		}

		Long orderId = request.orderId();
		String requestedTokenHash = null;
		if (request.token() != null) {
			requestedTokenHash = hashToken(request.token());
			PickupRecord tokenRecord = pickupRecordRepository.findByTokenHash(requestedTokenHash)
					.orElseThrow(() -> new PickupNotFoundException("The pickup token is invalid."));
			orderId = tokenRecord.getOrder().getId();
		}

		Long resolvedOrderId = orderId;
		Order order = orderRepository.findByIdForUpdate(resolvedOrderId)
				.orElseThrow(() -> new OrderNotFoundException("Order " + resolvedOrderId + " was not found."));
		if (order.getStatus() != OrderStatus.READY) {
			throw new PickupConflictException("Only ready orders can be collected.");
		}
		if (clock.instant().isBefore(order.getMenu().getServiceStartAt())) {
			throw new PickupConflictException("Pickup is unavailable before the meal service starts.");
		}

		PickupRecord record = pickupRecordRepository.findByOrderIdForUpdate(resolvedOrderId)
				.orElseGet(() -> new PickupRecord(order, createHashedToken()));
		if (requestedTokenHash != null && !requestedTokenHash.equals(record.getTokenHash().trim())) {
			throw new PickupNotFoundException("The pickup token is invalid or has been replaced.");
		}
		record.collect(pickupStaff, clock.instant());
		order.markCollected();
		pickupRecordRepository.save(record);
		orderRepository.save(order);
		return new PickupVerificationResponse(
				order.getId(),
				order.getUser().getName(),
				order.getStatus(),
				record.getCollectedAt(),
				pickupStaff.getName());
	}

	private boolean isPickupEligible(OrderStatus status) {
		return status == OrderStatus.CONFIRMED
				|| status == OrderStatus.PREPARING
				|| status == OrderStatus.READY;
	}

	private String createToken() {
		byte[] randomBytes = new byte[32];
		secureRandom.nextBytes(randomBytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
	}

	private String createHashedToken() {
		return hashToken(createToken());
	}

	private String hashToken(String token) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256")
					.digest(token.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		}
		catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 is required to secure pickup tokens.", exception);
		}
	}
}
