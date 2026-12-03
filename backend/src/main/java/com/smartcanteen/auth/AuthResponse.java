package com.smartcanteen.auth;

import com.smartcanteen.user.UserRole;

public record AuthResponse(
		Long userId,
		String name,
		String email,
		UserRole role,
		String accessToken,
		String tokenType,
		long expiresInSeconds) {
}
