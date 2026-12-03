package com.smartcanteen.auth;

import java.util.Locale;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.smartcanteen.user.User;
import com.smartcanteen.user.UserRepository;
import com.smartcanteen.user.UserRole;

@Component
@ConditionalOnProperty(name = "smartcanteen.bootstrap-admin.enabled", havingValue = "true")
public class InitialAdminBootstrap implements ApplicationRunner {

	private static final Logger logger = LoggerFactory.getLogger(InitialAdminBootstrap.class);
	private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final String name;
	private final String email;
	private final String password;

	public InitialAdminBootstrap(
			UserRepository userRepository,
			PasswordEncoder passwordEncoder,
			@Value("${smartcanteen.bootstrap-admin.name:}") String name,
			@Value("${smartcanteen.bootstrap-admin.email:}") String email,
			@Value("${smartcanteen.bootstrap-admin.password:}") String password) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.name = name;
		this.email = email;
		this.password = password;
	}

	@Override
	public void run(ApplicationArguments args) {
		String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
		if (name.isBlank() || !EMAIL_PATTERN.matcher(normalizedEmail).matches()) {
			throw new IllegalStateException("A valid bootstrap administrator name and email are required.");
		}
		if (password.isBlank() || password.length() < 8) {
			throw new IllegalStateException("Bootstrap administrator password must contain at least 8 characters.");
		}
		BcryptPasswordPolicy.validate(password);

		if (userRepository.existsByRole(UserRole.CANTEEN_ADMIN)) {
			throw new IllegalStateException("An administrator already exists; bootstrap was refused.");
		}
		if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
			throw new IllegalStateException("The bootstrap administrator email is already in use.");
		}

		User administrator = new User(
				name.trim(),
				normalizedEmail,
				passwordEncoder.encode(password),
				UserRole.CANTEEN_ADMIN);
		userRepository.saveAndFlush(administrator);
		logger.info("Initial CANTEEN_ADMIN account provisioned.");
	}
}
