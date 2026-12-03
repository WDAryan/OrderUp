package com.smartcanteen.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.smartcanteen.user.User;
import com.smartcanteen.user.UserRepository;
import com.smartcanteen.user.UserRole;

class InitialAdminBootstrapTest {

	private final UserRepository userRepository = mock(UserRepository.class);
	private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

	@Test
	void createsAdminOnlyAfterHashingPasswordAndCheckingForExistingAdmin() {
		when(userRepository.existsByRole(UserRole.CANTEEN_ADMIN)).thenReturn(false);
		when(userRepository.existsByEmailIgnoreCase("admin@example.com")).thenReturn(false);
		when(passwordEncoder.encode("strong-admin-password")).thenReturn("bcrypt-hash");
		when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
		InitialAdminBootstrap bootstrap = new InitialAdminBootstrap(
				userRepository,
				passwordEncoder,
				"Canteen Admin",
				"Admin@Example.com",
				"strong-admin-password");

		bootstrap.run(mock(ApplicationArguments.class));

		ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
		verify(userRepository).saveAndFlush(userCaptor.capture());
		assertEquals("admin@example.com", userCaptor.getValue().getEmail());
		assertEquals("bcrypt-hash", userCaptor.getValue().getPasswordHash());
		assertEquals(UserRole.CANTEEN_ADMIN, userCaptor.getValue().getRole());
	}

	@Test
	void refusesToCreateAnAdminWhenOneAlreadyExists() {
		when(userRepository.existsByRole(UserRole.CANTEEN_ADMIN)).thenReturn(true);
		InitialAdminBootstrap bootstrap = new InitialAdminBootstrap(
				userRepository,
				passwordEncoder,
				"Canteen Admin",
				"admin@example.com",
				"strong-admin-password");

		assertThrows(IllegalStateException.class, () -> bootstrap.run(mock(ApplicationArguments.class)));
	}
}
