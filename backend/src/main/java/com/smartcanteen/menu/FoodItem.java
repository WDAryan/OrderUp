package com.smartcanteen.menu;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "food_items")
public class FoodItem {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "food_item_id")
	private Long id;

	@Column(name = "name", nullable = false, length = 120)
	private String name;

	@Column(name = "description", columnDefinition = "text")
	private String description;

	@Column(name = "category", nullable = false, length = 60)
	private String category = "Uncategorized";

	@Column(name = "is_active", nullable = false)
	private boolean active = true;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected FoodItem() {
	}

	public FoodItem(String name, String description) {
		this(name, description, "Uncategorized");
	}

	public FoodItem(String name, String description, String category) {
		this.name = name;
		this.description = description;
		this.category = category;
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

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public String getCategory() {
		return category;
	}

	public boolean isActive() {
		return active;
	}

	public void update(String name, String description, boolean active) {
		update(name, description, category, active);
	}

	public void update(String name, String description, String category, boolean active) {
		this.name = name;
		this.description = description;
		this.category = category;
		this.active = active;
	}
}
