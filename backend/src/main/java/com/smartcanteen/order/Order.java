package com.smartcanteen.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.smartcanteen.menu.DailyMenu;
import com.smartcanteen.user.User;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity(name = "CanteenOrder")
@Table(name = "orders")
public class Order {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "order_id")
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "menu_id", nullable = false)
	private DailyMenu menu;

	@Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
	private BigDecimal totalAmount;

	@Enumerated(EnumType.STRING)
	@Column(name = "order_status", nullable = false, length = 24)
	private OrderStatus status = OrderStatus.PENDING_PAYMENT;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@OneToMany(mappedBy = "customerOrder", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<OrderItem> items = new ArrayList<>();

	protected Order() {
	}

	public Order(User user, DailyMenu menu, BigDecimal totalAmount) {
		this.user = user;
		this.menu = menu;
		this.totalAmount = totalAmount;
	}

	@PrePersist
	void initializeTimestamps() {
		Instant now = Instant.now();
		createdAt = now;
		updatedAt = now;
	}

	@PreUpdate
	void updateTimestamp() {
		updatedAt = Instant.now();
	}

	public void addItem(OrderItem item) {
		items.add(item);
		item.assignOrder(this);
	}

	public void replaceItems(List<OrderItem> replacementItems, BigDecimal replacementTotal) {
		List<Long> replacementMenuItemIds = replacementItems.stream()
				.map(item -> item.getMenuItem().getId())
				.toList();
		items.removeIf(item -> !replacementMenuItemIds.contains(item.getMenuItem().getId()));
		for (OrderItem replacement : replacementItems) {
			OrderItem existing = items.stream()
					.filter(item -> item.getMenuItem().getId().equals(replacement.getMenuItem().getId()))
					.findFirst()
					.orElse(null);
			if (existing == null) {
				addItem(replacement);
			}
			else {
				existing.updateQuantityAndPrice(replacement.getQuantity(), replacement.getUnitPrice());
			}
		}
		totalAmount = replacementTotal;
	}

	public void cancel() {
		status = OrderStatus.CANCELLED;
	}

	public void confirm() {
		if (status != OrderStatus.PENDING_PAYMENT) {
			throw new OrderConflictException("Only orders awaiting payment can be confirmed.");
		}
		status = OrderStatus.CONFIRMED;
	}

	public void startPreparing() {
		if (status != OrderStatus.CONFIRMED) {
			throw new OrderConflictException("Only confirmed orders can enter preparation.");
		}
		status = OrderStatus.PREPARING;
	}

	public void markReady() {
		if (status != OrderStatus.PREPARING) {
			throw new OrderConflictException("Only orders being prepared can be marked ready.");
		}
		status = OrderStatus.READY;
	}

	public void markCollected() {
		if (status != OrderStatus.READY) {
			throw new OrderConflictException("Only ready orders can be collected.");
		}
		status = OrderStatus.COLLECTED;
	}

	public Long getId() {
		return id;
	}

	public User getUser() {
		return user;
	}

	public DailyMenu getMenu() {
		return menu;
	}

	public BigDecimal getTotalAmount() {
		return totalAmount;
	}

	public OrderStatus getStatus() {
		return status;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public List<OrderItem> getItems() {
		return items;
	}
}
