package com.smartcanteen.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.Base64;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.smartcanteen.user.RegistrationRole;
import com.smartcanteen.user.User;
import com.smartcanteen.user.UserRepository;
import com.smartcanteen.user.UserRole;

class AuthServiceTest {

	private final UserRepository userRepository = mock(UserRepository.class);
	private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
	private final AuthenticationManager authenticationManager = mock(AuthenticationManager.class);
	private final JwtTokenService jwtTokenService = new JwtTokenService(
			Base64.getEncoder().encodeToString(new byte[32]),
			Duration.ofMinutes(5));
	private final AuthService authService = new AuthService(
			userRepository, passwordEncoder, authenticationManager, jwtTokenService);

	@BeforeEach
	void setUp() {
		when(passwordEncoder.encode("strong-password")).thenReturn("bcrypt-hash");
	}

	@Test
	void registrationNormalizesEmailAndStoresOnlyEncodedPassword() {
		when(userRepository.existsByEmailIgnoreCase("student@example.com")).thenReturn(false);
		when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

		AuthResponse response = authService.register(new RegisterRequest(
				"  Example Student  ",
				" Student@Example.com ",
				"strong-password",
				RegistrationRole.STUDENT));

		ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
		verify(userRepository).save(userCaptor.capture());
		User savedUser = userCaptor.getValue();
		assertEquals("Example Student", savedUser.getName());
		assertEquals("student@example.com", savedUser.getEmail());
		assertEquals("bcrypt-hash", savedUser.getPasswordHash());
		assertEquals(UserRole.STUDENT, savedUser.getRole());
		assertEquals("student@example.com", response.email());
		assertTrue(response.accessToken().length() > 0);
	}

	@Test
	void registrationRejectsAnExistingEmail() {
		when(userRepository.existsByEmailIgnoreCase("student@example.com")).thenReturn(true);

		assertThrows(UserAlreadyExistsException.class, () -> authService.register(new RegisterRequest(
				"Example Student",
				"student@example.com",
				"strong-password",
				RegistrationRole.STUDENT)));
	}

	@Test
	void registrationRejectsPasswordsThatExceedBcryptByteLimit() {
		String multibytePassword = "\u00e9".repeat(37);

		assertThrows(PasswordTooLongException.class, () -> authService.register(new RegisterRequest(
				"Example Student",
				"student@example.com",
				multibytePassword,
				RegistrationRole.STUDENT)));
	}

	@Test
	void loginAuthenticatesNormalizedEmailBeforeIssuingToken() {
		User user = new User("Example Student", "student@example.com", "bcrypt-hash", UserRole.STUDENT);
		when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(mock(Authentication.class));
		when(userRepository.findByEmailIgnoreCase("student@example.com")).thenReturn(Optional.of(user));

		AuthResponse response = authService.login(new LoginRequest(" Student@Example.com ", "strong-password"));

		assertEquals("student@example.com", response.email());
		verify(authenticationManager).authenticate(any(Authentication.class));
	}
}
