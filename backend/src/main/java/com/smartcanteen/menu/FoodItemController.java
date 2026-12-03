package com.smartcanteen.menu;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/food-items")
@PreAuthorize("hasRole('CANTEEN_ADMIN')")
public class FoodItemController {

	private final FoodItemService foodItemService;

	public FoodItemController(FoodItemService foodItemService) {
		this.foodItemService = foodItemService;
	}

	@PostMapping
	public ResponseEntity<FoodItemResponse> create(@Valid @RequestBody CreateFoodItemRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(foodItemService.create(request));
	}

	@GetMapping
	public List<FoodItemResponse> getAll() {
		return foodItemService.getAll();
	}

	@PutMapping("/{foodItemId}")
	public FoodItemResponse update(
			@PathVariable Long foodItemId,
			@Valid @RequestBody UpdateFoodItemRequest request) {
		return foodItemService.update(foodItemId, request);
	}

	@DeleteMapping("/{foodItemId}")
	public ResponseEntity<Void> deactivate(@PathVariable Long foodItemId) {
		foodItemService.deactivate(foodItemId);
		return ResponseEntity.noContent().build();
	}
}
