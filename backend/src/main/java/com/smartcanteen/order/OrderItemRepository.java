package com.smartcanteen.order;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.smartcanteen.demand.ItemDemandRow;
import com.smartcanteen.mealsession.MealSessionName;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

	@Query("""
			select coalesce(sum(orderItem.quantity), 0)
			from OrderItem orderItem
			where orderItem.customerOrder.menu.menuDate = :menuDate
				and orderItem.customerOrder.status = :status
			""")
	long sumMealsByMenuDateAndOrderStatus(
			@Param("menuDate") LocalDate menuDate,
			@Param("status") OrderStatus status);

	@Query("""
			select new com.smartcanteen.demand.ItemDemandRow(
				menuItem.id,
				foodItem.name,
				sum(orderItem.quantity),
				sum(orderItem.unitPrice * orderItem.quantity))
			from OrderItem orderItem
			join orderItem.customerOrder customerOrder
			join customerOrder.menu menu
			join orderItem.menuItem menuItem
			join menuItem.foodItem foodItem
			where menu.menuDate = :menuDate
				and menu.session.name = :sessionName
				and customerOrder.status in :includedStatuses
			group by menuItem.id, foodItem.name
			order by foodItem.name
			""")
	List<ItemDemandRow> findDemand(
			@Param("menuDate") LocalDate menuDate,
			@Param("sessionName") MealSessionName sessionName,
			@Param("includedStatuses") List<OrderStatus> includedStatuses);
}
