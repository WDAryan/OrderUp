package com.smartcanteen.menu;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FoodItemService {

	private final FoodItemRepository foodItemRepository;
	private final MenuItemRepository menuItemRepository;

	public FoodItemService(FoodItemRepository foodItemRepository, MenuItemRepository menuItemRepository) {
		this.foodItemRepository = foodItemRepository;
		this.menuItemRepository = menuItemRepository;
	}

	@Transactional
	public FoodItemResponse create(CreateFoodItemRequest request) {
		String description = request.description() == null || request.description().isBlank()
				? null
				: request.description().trim();
		String category = normalizeCategory(request.category(), "Uncategorized");
		FoodItem foodItem = new FoodItem(request.name().trim(), description, category);
		return FoodItemResponse.from(foodItemRepository.save(foodItem));
	}

	@Transactional(readOnly = true)
	public List<FoodItemResponse> getAll() {
		return foodItemRepository.findAllByOrderByNameAsc().stream()
				.map(FoodItemResponse::from)
				.toList();
	}

	@Transactional
	public FoodItemResponse update(Long foodItemId, UpdateFoodItemRequest request) {
		FoodItem foodItem = foodItemRepository.findById(foodItemId)
				.orElseThrow(() -> new FoodItemNotFoundException(foodItemId));
		String description = request.description() == null || request.description().isBlank()
				? null
				: request.description().trim();
		String category = normalizeCategory(request.category(), foodItem.getCategory());
		foodItem.update(request.name().trim(), description, category, request.active());
		if (!request.active()) {
			menuItemRepository.findAllByFoodItem_Id(foodItemId).forEach(item -> item.updateAvailability(false));
		}
		return FoodItemResponse.from(foodItemRepository.save(foodItem));
	}

	private String normalizeCategory(String category, String fallback) {
		return category == null || category.isBlank() ? fallback : category.trim();
	}

	@Transactional
	public void deactivate(Long foodItemId) {
		FoodItem foodItem = foodItemRepository.findById(foodItemId)
				.orElseThrow(() -> new FoodItemNotFoundException(foodItemId));
		foodItem.update(foodItem.getName(), foodItem.getDescription(), false);
		menuItemRepository.findAllByFoodItem_Id(foodItemId).forEach(item -> item.updateAvailability(false));
		foodItemRepository.save(foodItem);
	}
}
