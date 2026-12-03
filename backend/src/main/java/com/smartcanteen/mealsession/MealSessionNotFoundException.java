package com.smartcanteen.mealsession;

public class MealSessionNotFoundException extends RuntimeException {

	public MealSessionNotFoundException(Long sessionId) {
		super("Meal session " + sessionId + " was not found.");
	}

	public MealSessionNotFoundException(String message) {
		super(message);
	}
}
