package com.smartcanteen.menu;

public record FoodItemResponse(Long id, String name, String description, String category, boolean active) {

	static FoodItemResponse from(FoodItem foodItem) {
		return new FoodItemResponse(
				foodItem.getId(),
				foodItem.getName(),
				foodItem.getDescription(),
				foodItem.getCategory(),
				foodItem.isActive());
	}
}
