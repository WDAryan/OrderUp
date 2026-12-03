package com.smartcanteen.menu;

import java.math.BigDecimal;

public record MenuItemResponse(
		Long id,
		Long foodItemId,
		String name,
		String description,
		String category,
		BigDecimal price,
		boolean available) {

	static MenuItemResponse from(MenuItem menuItem) {
		FoodItem foodItem = menuItem.getFoodItem();
		return new MenuItemResponse(
				menuItem.getId(),
				foodItem.getId(),
				foodItem.getName(),
				foodItem.getDescription(),
				foodItem.getCategory(),
				menuItem.getPrice(),
				menuItem.isAvailable());
	}
}
