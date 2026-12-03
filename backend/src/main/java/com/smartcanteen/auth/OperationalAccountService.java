package com.smartcanteen.auth;

import java.util.Locale;
import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.smartcanteen.user.User;
import com.smartcanteen.user.UserRepository;
import com.smartcanteen.user.UserRole;

@Service
public class OperationalAccountService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;

	public OperationalAccountService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Transactional
	public OperationalAccountResponse create(CreateOperationalAccountRequest request) {
		BcryptPasswordPolicy.validate(request.password());
		String email = request.email().trim().toLowerCase(Locale.ROOT);
		if (userRepository.existsByEmailIgnoreCase(email)) {
			throw new UserAlreadyExistsException();
		}

		User user = new User(
				request.name().trim(),
				email,
				passwordEncoder.encode(request.password()),
				UserRole.valueOf(request.role().name()));
		return OperationalAccountResponse.from(userRepository.save(user));
	}

	@Transactional(readOnly = true)
	public List<OperationalAccountResponse> getAll() {
		return userRepository.findAllByOrderByNameAsc().stream()
				.map(OperationalAccountResponse::from)
				.toList();
	}
}
