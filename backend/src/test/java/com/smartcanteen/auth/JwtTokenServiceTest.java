package com.smartcanteen.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Base64;

import org.junit.jupiter.api.Test;

import com.smartcanteen.user.UserRole;

import io.jsonwebtoken.JwtException;

class JwtTokenServiceTest {

	private final JwtTokenService jwtTokenService = new JwtTokenService(
			Base64.getEncoder().encodeToString(new byte[32]),
			Duration.ofMinutes(5));

	@Test
	void createsTokenForEmailAndRole() {
		String token = jwtTokenService.createAccessToken("student@example.com", UserRole.STUDENT);

		assertEquals("student@example.com", jwtTokenService.getSubject(token));
		assertTrue(jwtTokenService.getAccessTokenTtl().toMinutes() == 5);
	}

	@Test
	void rejectsMalformedToken() {
		assertThrows(JwtException.class, () -> jwtTokenService.getSubject("not.a.jwt"));
	}
}
