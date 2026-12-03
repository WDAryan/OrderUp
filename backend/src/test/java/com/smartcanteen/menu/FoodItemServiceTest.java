package com.smartcanteen.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;

class FoodItemServiceTest {

	private final FoodItemRepository foodItemRepository = mock(FoodItemRepository.class);
	private final MenuItemRepository menuItemRepository = mock(MenuItemRepository.class);
	private final FoodItemService foodItemService = new FoodItemService(foodItemRepository, menuItemRepository);

	@Test
	void trimsAndReturnsAnAssignedCategory() {
		when(foodItemRepository.save(any(FoodItem.class))).thenAnswer(invocation -> invocation.getArgument(0));

		FoodItemResponse response = foodItemService.create(
				new CreateFoodItemRequest("Paneer Wrap", "Freshly grilled", "  Main Course  "));

		assertEquals("Main Course", response.category());
	}

	@Test
	void defaultsMissingCategoriesToUncategorized() {
		when(foodItemRepository.save(any(FoodItem.class))).thenAnswer(invocation -> invocation.getArgument(0));

		FoodItemResponse response = foodItemService.create(
				new CreateFoodItemRequest("Paneer Wrap", null, null));

		assertEquals("Uncategorized", response.category());
	}

	@Test
	void updatesAnExistingCategory() {
		FoodItem foodItem = new FoodItem("Paneer Wrap", null, "Snacks");
		when(foodItemRepository.findById(1L)).thenReturn(Optional.of(foodItem));
		when(foodItemRepository.save(foodItem)).thenReturn(foodItem);

		FoodItemResponse response = foodItemService.update(
				1L,
				new UpdateFoodItemRequest("Paneer Wrap", null, "Main Course", true));

		assertEquals("Main Course", response.category());
	}

	@Test
	void preservesExistingCategoryWhenAnOlderUpdateOmitsIt() {
		FoodItem foodItem = new FoodItem("Paneer Wrap", null, "Snacks");
		when(foodItemRepository.findById(1L)).thenReturn(Optional.of(foodItem));
		when(foodItemRepository.save(foodItem)).thenReturn(foodItem);

		FoodItemResponse response = foodItemService.update(
				1L,
				new UpdateFoodItemRequest("Paneer Wrap", null, null, true));

		assertEquals("Snacks", response.category());
	}
}
