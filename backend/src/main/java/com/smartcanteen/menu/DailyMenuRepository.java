package com.smartcanteen.menu;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Collection;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

import com.smartcanteen.mealsession.MealSessionName;

public interface DailyMenuRepository extends JpaRepository<DailyMenu, Long> {

	boolean existsByMenuDateAndSession_Id(LocalDate menuDate, Long sessionId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select menu from DailyMenu menu where menu.id = :menuId")
	Optional<DailyMenu> findByIdForOrder(@Param("menuId") Long menuId);

	Optional<DailyMenu> findByMenuDateAndSession_NameAndStatus(
			LocalDate menuDate, MealSessionName sessionName, MenuStatus status);

	Optional<DailyMenu> findByMenuDateAndSession_NameAndStatusIn(
			LocalDate menuDate, MealSessionName sessionName, Collection<MenuStatus> statuses);

	List<DailyMenu> findAllByMenuDateOrderBySession_IdAsc(LocalDate menuDate);
}
