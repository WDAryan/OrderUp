package com.smartcanteen.mealsession;

import java.time.Instant;
import java.time.LocalTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "meal_sessions")
public class MealSession {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "session_id")
	private Long id;

	@Enumerated(EnumType.STRING)
	@Column(name = "session_name", nullable = false, unique = true, length = 20)
	private MealSessionName name;

	@Column(name = "default_start_time")
	private LocalTime defaultStartTime;

	@Column(name = "default_end_time")
	private LocalTime defaultEndTime;

	@Column(name = "is_active", nullable = false)
	private boolean active = true;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected MealSession() {
	}

	public MealSession(MealSessionName name) {
		this.name = name;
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

	public MealSessionName getName() {
		return name;
	}

	public LocalTime getDefaultStartTime() {
		return defaultStartTime;
	}

	public LocalTime getDefaultEndTime() {
		return defaultEndTime;
	}

	public boolean isActive() {
		return active;
	}

	public void updateDefaultTimes(LocalTime startTime, LocalTime endTime) {
		this.defaultStartTime = startTime;
		this.defaultEndTime = endTime;
	}
}
