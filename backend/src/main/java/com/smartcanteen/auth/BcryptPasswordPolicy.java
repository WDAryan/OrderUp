package com.smartcanteen.auth;

import java.nio.charset.StandardCharsets;

public final class BcryptPasswordPolicy {

	private static final int MAX_PASSWORD_BYTES = 72;

	private BcryptPasswordPolicy() {
	}

	public static void validate(String password) {
		if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
			throw new PasswordTooLongException();
		}
	}
}
