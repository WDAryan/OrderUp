package com.smartcanteen.mealsession;

public class InvalidMealSessionTimingException extends RuntimeException {

	public InvalidMealSessionTimingException() {
		super("Meal session end time must be after its start time.");
	}
}
