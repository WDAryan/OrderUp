package com.smartcanteen.menu;

import java.util.Collection;
import java.util.List;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MenuItemRepository extends JpaRepository<MenuItem, Long> {

	List<MenuItem> findAllByFoodItem_Id(Long foodItemId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select item from MenuItem item where item.id in :itemIds order by item.id")
	List<MenuItem> findAllByIdInForOrder(@Param("itemIds") Collection<Long> itemIds);
}
