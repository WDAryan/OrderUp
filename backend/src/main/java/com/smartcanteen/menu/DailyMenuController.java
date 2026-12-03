package com.smartcanteen.menu;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.smartcanteen.mealsession.MealSessionName;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class DailyMenuController {

	private final DailyMenuService dailyMenuService;

	public DailyMenuController(DailyMenuService dailyMenuService) {
		this.dailyMenuService = dailyMenuService;
	}

	@GetMapping("/menus")
	public DailyMenuResponse getPublished(
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
			@RequestParam MealSessionName session) {
		return dailyMenuService.getPublished(date, session);
	}

	@GetMapping("/admin/menus")
	@PreAuthorize("hasRole('CANTEEN_ADMIN')")
	public List<DailyMenuResponse> getForAdministration(
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
		return dailyMenuService.getForAdministration(date);
	}

	@PostMapping("/admin/menus")
	@PreAuthorize("hasRole('CANTEEN_ADMIN')")
	public ResponseEntity<DailyMenuResponse> create(@Valid @RequestBody CreateDailyMenuRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(dailyMenuService.create(request));
	}

	@PutMapping("/admin/menus/{menuId}")
	@PreAuthorize("hasRole('CANTEEN_ADMIN')")
	public DailyMenuResponse updateServiceStartTime(
			@PathVariable Long menuId,
			@Valid @RequestBody UpdateDailyMenuRequest request) {
		return dailyMenuService.updateServiceStartTime(menuId, request.serviceStartTime());
	}

	@PostMapping("/admin/menus/{menuId}/items")
	@PreAuthorize("hasRole('CANTEEN_ADMIN')")
	public ResponseEntity<MenuItemResponse> addItem(
			@PathVariable Long menuId,
			@Valid @RequestBody CreateMenuItemRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(
				dailyMenuService.addItem(menuId, request.foodItemId(), request.price()));
	}

	@PostMapping("/admin/menus/{menuId}/publish")
	@PreAuthorize("hasRole('CANTEEN_ADMIN')")
	public DailyMenuResponse publish(@PathVariable Long menuId) {
		return dailyMenuService.publish(menuId);
	}

	@PatchMapping("/admin/menu-items/{menuItemId}")
	@PreAuthorize("hasRole('CANTEEN_ADMIN')")
	public MenuItemResponse updateAvailability(
			@PathVariable Long menuItemId,
			@Valid @RequestBody UpdateMenuItemAvailabilityRequest request) {
		return dailyMenuService.updateAvailability(menuItemId, request.available());
	}

	@PatchMapping("/admin/menu-items/{menuItemId}/price")
	@PreAuthorize("hasRole('CANTEEN_ADMIN')")
	public MenuItemResponse updatePrice(
			@PathVariable Long menuItemId,
			@Valid @RequestBody UpdateMenuItemPriceRequest request) {
		return dailyMenuService.updatePrice(menuItemId, request.price());
	}

	@DeleteMapping("/admin/menus/{menuId}/items/{menuItemId}")
	@PreAuthorize("hasRole('CANTEEN_ADMIN')")
	public ResponseEntity<Void> removeItem(
			@PathVariable Long menuId,
			@PathVariable Long menuItemId) {
		dailyMenuService.removeItem(menuId, menuItemId);
		return ResponseEntity.noContent().build();
	}
}
