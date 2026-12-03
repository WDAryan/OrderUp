package com.smartcanteen.menu;

import java.time.Duration;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.smartcanteen.mealsession.MealSession;
import com.smartcanteen.mealsession.MealSessionName;
import com.smartcanteen.mealsession.MealSessionNotFoundException;
import com.smartcanteen.mealsession.MealSessionRepository;

@Service
public class DailyMenuService {

	private static final ZoneId BUSINESS_TIME_ZONE = ZoneId.of("Asia/Kolkata");
	private static final Duration ORDERING_LEAD_TIME = Duration.ofHours(2);
	private static final Duration PAYMENT_GRACE_PERIOD = Duration.ofMinutes(5);

	private final DailyMenuRepository dailyMenuRepository;
	private final MealSessionRepository mealSessionRepository;
	private final FoodItemRepository foodItemRepository;
	private final MenuItemRepository menuItemRepository;
	private final Clock clock;

	public DailyMenuService(
			DailyMenuRepository dailyMenuRepository,
			MealSessionRepository mealSessionRepository,
			FoodItemRepository foodItemRepository,
			MenuItemRepository menuItemRepository,
			Clock clock) {
		this.dailyMenuRepository = dailyMenuRepository;
		this.mealSessionRepository = mealSessionRepository;
		this.foodItemRepository = foodItemRepository;
		this.menuItemRepository = menuItemRepository;
		this.clock = clock;
	}

	@Transactional
	public DailyMenuResponse create(CreateDailyMenuRequest request) {
		MealSession session = mealSessionRepository.findByName(request.session())
				.orElseThrow(() -> new MealSessionNotFoundException(
						"Meal session " + request.session() + " was not found."));
		if (!session.isActive()) {
			throw new MenuConflictException("The selected meal session is inactive.");
		}
		if (dailyMenuRepository.existsByMenuDateAndSession_Id(request.menuDate(), session.getId())) {
			throw new MenuConflictException("A menu already exists for that date and meal session.");
		}

		LocalTime serviceStartTime = request.serviceStartTime() == null
				? session.getDefaultStartTime()
				: request.serviceStartTime();
		if (serviceStartTime == null) {
			throw new MenuConflictException(
					"Configure a default meal-session start time or provide a serviceStartTime override.");
		}

		Instant serviceStartAt = toInstant(request.menuDate(), serviceStartTime);
		Instant orderingCutoffAt = serviceStartAt.minus(ORDERING_LEAD_TIME);
		Instant settlementDeadlineAt = orderingCutoffAt.plus(PAYMENT_GRACE_PERIOD);
		DailyMenu menu = new DailyMenu(
				session, request.menuDate(), serviceStartAt, orderingCutoffAt, settlementDeadlineAt);
		return toResponse(dailyMenuRepository.save(menu));
	}

	@Transactional
	public DailyMenuResponse updateServiceStartTime(Long menuId, LocalTime serviceStartTime) {
		DailyMenu menu = findMenu(menuId);
		if (menu.getStatus() != MenuStatus.DRAFT) {
			throw new MenuConflictException("Only a draft menu can be updated.");
		}

		Instant serviceStartAt = toInstant(menu.getMenuDate(), serviceStartTime);
		Instant orderingCutoffAt = serviceStartAt.minus(ORDERING_LEAD_TIME);
		Instant settlementDeadlineAt = orderingCutoffAt.plus(PAYMENT_GRACE_PERIOD);
		menu.updateServiceTimes(serviceStartAt, orderingCutoffAt, settlementDeadlineAt);
		return toResponse(dailyMenuRepository.save(menu));
	}

	@Transactional
	public MenuItemResponse addItem(Long menuId, Long foodItemId, java.math.BigDecimal price) {
		DailyMenu menu = findMenu(menuId);
		if (menu.getStatus() != MenuStatus.DRAFT) {
			throw new MenuConflictException("Items can only be added to a draft menu.");
		}
		FoodItem foodItem = foodItemRepository.findById(foodItemId)
				.orElseThrow(() -> new FoodItemNotFoundException(foodItemId));
		if (!foodItem.isActive()) {
			throw new MenuConflictException("Inactive food items cannot be added to a menu.");
		}
		if (menu.getItems().stream().anyMatch(item -> item.getFoodItem().getId().equals(foodItemId))) {
			throw new MenuConflictException("That food item is already in this menu.");
		}

		MenuItem menuItem = new MenuItem(foodItem, price);
		menu.addItem(menuItem);
		dailyMenuRepository.save(menu);
		return MenuItemResponse.from(menuItem);
	}

	@Transactional
	public DailyMenuResponse publish(Long menuId) {
		DailyMenu menu = findMenu(menuId);
		if (menu.getStatus() != MenuStatus.DRAFT) {
			throw new MenuConflictException("Only a draft menu can be published.");
		}
		if (menu.getItems().stream().noneMatch(MenuItem::isAvailable)) {
			throw new MenuConflictException("A menu needs at least one available item before it can be published.");
		}

		menu.publish();
		return toResponse(dailyMenuRepository.save(menu));
	}

	@Transactional
	public MenuItemResponse updateAvailability(Long menuItemId, boolean available) {
		MenuItem menuItem = menuItemRepository.findById(menuItemId)
				.orElseThrow(() -> new MenuNotFoundException("Menu item " + menuItemId + " was not found."));
		menuItem.updateAvailability(available);
		return MenuItemResponse.from(menuItemRepository.save(menuItem));
	}

	@Transactional
	public MenuItemResponse updatePrice(Long menuItemId, java.math.BigDecimal price) {
		MenuItem menuItem = menuItemRepository.findById(menuItemId)
				.orElseThrow(() -> new MenuNotFoundException("Menu item " + menuItemId + " was not found."));
		DailyMenu menu = menuItem.getMenu();
		if (menu.getStatus() != MenuStatus.DRAFT
				&& (menu.getStatus() != MenuStatus.PUBLISHED
						|| !clock.instant().isBefore(menu.getOrderingCutoffAt()))) {
			throw new MenuConflictException("The menu item price can no longer be changed.");
		}
		menuItem.updatePrice(price);
		return MenuItemResponse.from(menuItemRepository.save(menuItem));
	}

	@Transactional
	public void removeItem(Long menuId, Long menuItemId) {
		DailyMenu menu = findMenu(menuId);
		if (menu.getStatus() != MenuStatus.DRAFT) {
			throw new MenuConflictException("Items can only be removed from a draft menu.");
		}
		MenuItem menuItem = menuItemRepository.findById(menuItemId)
				.orElseThrow(() -> new MenuNotFoundException("Menu item " + menuItemId + " was not found."));
		if (!menu.getId().equals(menuItem.getMenu().getId())) {
			throw new MenuConflictException("The menu item does not belong to this menu.");
		}
		menu.removeItem(menuItem);
		dailyMenuRepository.save(menu);
	}

	@Transactional(readOnly = true)
	public DailyMenuResponse getPublished(LocalDate menuDate, MealSessionName sessionName) {
		DailyMenu menu = dailyMenuRepository.findByMenuDateAndSession_NameAndStatus(
						menuDate, sessionName, MenuStatus.PUBLISHED)
				.orElseThrow(() -> new MenuNotFoundException(
						"No published menu exists for " + menuDate + " " + sessionName + "."));
		return toResponse(menu);
	}

	@Transactional(readOnly = true)
	public List<DailyMenuResponse> getForAdministration(LocalDate menuDate) {
		return dailyMenuRepository.findAllByMenuDateOrderBySession_IdAsc(menuDate).stream()
				.map(this::toResponse)
				.toList();
	}

	private DailyMenu findMenu(Long menuId) {
		return dailyMenuRepository.findById(menuId)
				.orElseThrow(() -> new MenuNotFoundException("Menu " + menuId + " was not found."));
	}

	private Instant toInstant(LocalDate menuDate, LocalTime serviceStartTime) {
		return LocalDateTime.of(menuDate, serviceStartTime)
				.atZone(BUSINESS_TIME_ZONE)
				.toInstant();
	}

	private DailyMenuResponse toResponse(DailyMenu menu) {
		return DailyMenuResponse.from(menu, BUSINESS_TIME_ZONE);
	}
}
