package com.smartcanteen.demand;

public class DemandNotReadyException extends RuntimeException {

	public DemandNotReadyException(String message) {
		super(message);
	}
}
