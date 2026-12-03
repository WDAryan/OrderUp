package com.smartcanteen.menu;

public class FoodItemNotFoundException extends RuntimeException {

	public FoodItemNotFoundException(Long foodItemId) {
		super("Food item " + foodItemId + " was not found.");
	}
}
