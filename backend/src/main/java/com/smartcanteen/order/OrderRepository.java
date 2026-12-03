package com.smartcanteen.order;

import java.util.List;
import java.util.Optional;
import java.time.LocalDate;
import java.math.BigDecimal;

import com.smartcanteen.mealsession.MealSessionName;
import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {

	@Query("""
			select distinct customerOrder
			from CanteenOrder customerOrder
			join fetch customerOrder.user
			join fetch customerOrder.menu menu
			join fetch menu.session
			left join fetch customerOrder.items
			where (:menuDate is null or menu.menuDate = :menuDate)
				and (:sessionName is null or menu.session.name = :sessionName)
				and (:status is null or customerOrder.status = :status)
			order by customerOrder.createdAt desc
			""")
	List<Order> findAllForAdministration(
			@Param("menuDate") LocalDate menuDate,
			@Param("sessionName") MealSessionName sessionName,
			@Param("status") OrderStatus status);

	@Query("""
			select distinct o
			from CanteenOrder o
			left join fetch o.items
			where o.user.id = :userId
			order by o.createdAt desc
			""")
	List<Order> findAllForUser(@Param("userId") Long userId);

	List<Order> findAllByStatusOrderByCreatedAtAsc(OrderStatus status);

	@Query("select o from CanteenOrder o where o.id = :orderId and o.user.id = :userId")
	Optional<Order> findByIdForUser(@Param("orderId") Long orderId, @Param("userId") Long userId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select o from CanteenOrder o where o.id = :orderId and o.user.id = :userId")
	Optional<Order> findByIdAndUserIdForUpdate(@Param("orderId") Long orderId, @Param("userId") Long userId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select o from CanteenOrder o where o.id = :orderId")
	Optional<Order> findByIdForUpdate(@Param("orderId") Long orderId);

	List<Order> findAllByMenu_MenuDateAndMenu_Session_NameAndStatusInOrderByCreatedAtAsc(
			LocalDate menuDate, MealSessionName sessionName, List<OrderStatus> statuses);

	long countByMenu_MenuDateAndMenu_Session_NameAndStatusIn(
			LocalDate menuDate, MealSessionName sessionName, List<OrderStatus> statuses);

	long countByStatus(OrderStatus status);

	long countByMenu_MenuDate(LocalDate menuDate);

	long countByMenu_MenuDateAndStatusIn(LocalDate menuDate, List<OrderStatus> statuses);

	long countByMenu_MenuDateAndStatus(LocalDate menuDate, OrderStatus status);

	@Query("""
			select coalesce(sum(o.totalAmount), 0)
			from CanteenOrder o
			where o.menu.menuDate = :menuDate and o.status in :includedStatuses
			""")
	BigDecimal sumConfirmedRevenue(
			@Param("menuDate") LocalDate menuDate,
			@Param("includedStatuses") List<OrderStatus> includedStatuses);
}
