package com.smartcanteen.order;

public class OrderConflictException extends RuntimeException {

	public OrderConflictException(String message) {
		super(message);
	}
}
