package com.smartcanteen.pickup;

import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PickupRecordRepository extends JpaRepository<PickupRecord, Long> {

	Optional<PickupRecord> findByOrder_Id(Long orderId);

	Optional<PickupRecord> findByTokenHash(String tokenHash);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select record from PickupRecord record where record.order.id = :orderId")
	Optional<PickupRecord> findByOrderIdForUpdate(@Param("orderId") Long orderId);
}
