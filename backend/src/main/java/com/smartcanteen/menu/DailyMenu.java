package com.smartcanteen.menu;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.smartcanteen.mealsession.MealSession;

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

@Entity
@Table(name = "daily_menus")
public class DailyMenu {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "menu_id")
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "session_id", nullable = false)
	private MealSession session;

	@Column(name = "menu_date", nullable = false)
	private LocalDate menuDate;

	@Column(name = "service_start_at", nullable = false)
	private Instant serviceStartAt;

	@Column(name = "ordering_cutoff_at", nullable = false)
	private Instant orderingCutoffAt;

	@Column(name = "settlement_deadline_at", nullable = false)
	private Instant settlementDeadlineAt;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 20)
	private MenuStatus status = MenuStatus.DRAFT;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@OneToMany(mappedBy = "menu", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<MenuItem> items = new ArrayList<>();

	protected DailyMenu() {
	}

	public DailyMenu(
			MealSession session,
			LocalDate menuDate,
			Instant serviceStartAt,
			Instant orderingCutoffAt,
			Instant settlementDeadlineAt) {
		this.session = session;
		this.menuDate = menuDate;
		this.serviceStartAt = serviceStartAt;
		this.orderingCutoffAt = orderingCutoffAt;
		this.settlementDeadlineAt = settlementDeadlineAt;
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

	public void addItem(MenuItem item) {
		items.add(item);
		item.assignMenu(this);
	}

	public void removeItem(MenuItem item) {
		items.remove(item);
	}

	public void updateServiceTimes(Instant serviceStartAt, Instant orderingCutoffAt, Instant settlementDeadlineAt) {
		this.serviceStartAt = serviceStartAt;
		this.orderingCutoffAt = orderingCutoffAt;
		this.settlementDeadlineAt = settlementDeadlineAt;
	}

	public void publish() {
		status = MenuStatus.PUBLISHED;
	}

	public Long getId() {
		return id;
	}

	public MealSession getSession() {
		return session;
	}

	public LocalDate getMenuDate() {
		return menuDate;
	}

	public Instant getServiceStartAt() {
		return serviceStartAt;
	}

	public Instant getOrderingCutoffAt() {
		return orderingCutoffAt;
	}

	public Instant getSettlementDeadlineAt() {
		return settlementDeadlineAt;
	}

	public MenuStatus getStatus() {
		return status;
	}

	public List<MenuItem> getItems() {
		return items;
	}
}
