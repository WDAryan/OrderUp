package com.smartcanteen.pickup;

public class PickupNotFoundException extends RuntimeException {

	public PickupNotFoundException(String message) {
		super(message);
	}
}
