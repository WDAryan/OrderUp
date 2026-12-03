package com.smartcanteen.pickup;

import java.time.Instant;

import com.smartcanteen.order.Order;
import com.smartcanteen.user.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "pickup_records")
public class PickupRecord {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "pickup_id")
	private Long id;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "order_id", nullable = false, unique = true)
	private Order order;

	@Column(name = "pickup_token_hash", nullable = false, unique = true, length = 64, columnDefinition = "varchar(64)")
	private String tokenHash;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "verified_by")
	private User verifiedBy;

	@Column(name = "collected_at")
	private Instant collectedAt;

	protected PickupRecord() {
	}

	public PickupRecord(Order order, String tokenHash) {
		this.order = order;
		this.tokenHash = tokenHash;
	}

	@PrePersist
	void initializeCollectionTime() {
		if (verifiedBy != null && collectedAt == null) {
			collectedAt = Instant.now();
		}
	}

	public void rotateToken(String tokenHash) {
		if (collectedAt != null) {
			throw new PickupConflictException("A collected order cannot receive a new pickup token.");
		}
		this.tokenHash = tokenHash;
	}

	public void collect(User pickupStaff, Instant collectedAt) {
		if (this.collectedAt != null) {
			throw new PickupConflictException("This order has already been collected.");
		}
		this.verifiedBy = pickupStaff;
		this.collectedAt = collectedAt;
	}

	public Long getId() {
		return id;
	}

	public Order getOrder() {
		return order;
	}

	public String getTokenHash() {
		return tokenHash;
	}

	public User getVerifiedBy() {
		return verifiedBy;
	}

	public Instant getCollectedAt() {
		return collectedAt;
	}
}
