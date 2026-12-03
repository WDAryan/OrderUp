package com.smartcanteen.menu;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "menu_items")
public class MenuItem {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "menu_item_id")
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "menu_id", nullable = false)
	private DailyMenu menu;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "food_item_id", nullable = false)
	private FoodItem foodItem;

	@Column(name = "price", nullable = false, precision = 10, scale = 2)
	private BigDecimal price;

	@Column(name = "is_available", nullable = false)
	private boolean available = true;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected MenuItem() {
	}

	public MenuItem(FoodItem foodItem, BigDecimal price) {
		this.foodItem = foodItem;
		this.price = price;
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

	void assignMenu(DailyMenu menu) {
		this.menu = menu;
	}

	public void updateAvailability(boolean available) {
		this.available = available;
	}

	public void updatePrice(BigDecimal price) {
		this.price = price;
	}

	public Long getId() {
		return id;
	}

	public DailyMenu getMenu() {
		return menu;
	}

	public FoodItem getFoodItem() {
		return foodItem;
	}

	public BigDecimal getPrice() {
		return price;
	}

	public boolean isAvailable() {
		return available;
	}
}
