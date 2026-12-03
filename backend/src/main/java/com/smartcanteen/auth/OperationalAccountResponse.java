package com.smartcanteen.auth;

import com.smartcanteen.user.User;
import com.smartcanteen.user.UserRole;

public record OperationalAccountResponse(
		Long id,
		String name,
		String email,
		UserRole role) {

	static OperationalAccountResponse from(User user) {
		return new OperationalAccountResponse(user.getId(), user.getName(), user.getEmail(), user.getRole());
	}
}
