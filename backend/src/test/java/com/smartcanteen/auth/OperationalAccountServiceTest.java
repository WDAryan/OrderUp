package com.smartcanteen.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.smartcanteen.user.User;
import com.smartcanteen.user.UserRepository;
import com.smartcanteen.user.UserRole;

class OperationalAccountServiceTest {

	private final UserRepository userRepository = mock(UserRepository.class);
	private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
	private final OperationalAccountService service =
			new OperationalAccountService(userRepository, passwordEncoder);

	@Test
	void createsKitchenAccountWithNormalizedEmailAndEncodedPassword() {
		when(userRepository.existsByEmailIgnoreCase("cook@example.com")).thenReturn(false);
		when(passwordEncoder.encode("strong-password")).thenReturn("bcrypt-hash");
		when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

		OperationalAccountResponse response = service.create(new CreateOperationalAccountRequest(
				" Kitchen Staff ",
				" Cook@Example.com ",
				"strong-password",
				OperationalAccountRole.KITCHEN_STAFF));

		ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
		verify(userRepository).save(userCaptor.capture());
		User created = userCaptor.getValue();
		assertEquals("Kitchen Staff", created.getName());
		assertEquals("cook@example.com", created.getEmail());
		assertEquals("bcrypt-hash", created.getPasswordHash());
		assertEquals(UserRole.KITCHEN_STAFF, created.getRole());
		assertEquals(UserRole.KITCHEN_STAFF, response.role());
	}

	@Test
	void rejectsAnEmailAlreadyAssignedToAnAccount() {
		when(userRepository.existsByEmailIgnoreCase("cook@example.com")).thenReturn(true);

		assertThrows(UserAlreadyExistsException.class, () -> service.create(
				new CreateOperationalAccountRequest(
						"Kitchen Staff",
						"cook@example.com",
						"strong-password",
						OperationalAccountRole.KITCHEN_STAFF)));
	}

	@Test
	void listsAccountsWithoutExposingPasswordHashes() {
		User account = new User("Kitchen Staff", "cook@example.com", "bcrypt-hash", UserRole.KITCHEN_STAFF);
		when(userRepository.findAllByOrderByNameAsc()).thenReturn(List.of(account));

		List<OperationalAccountResponse> response = service.getAll();

		assertEquals(1, response.size());
		assertEquals("cook@example.com", response.getFirst().email());
		assertEquals(UserRole.KITCHEN_STAFF, response.getFirst().role());
	}
}
