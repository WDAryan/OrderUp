package com.smartcanteen.auth;

import java.util.Locale;

import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.smartcanteen.user.User;
import com.smartcanteen.user.UserRepository;
import com.smartcanteen.user.UserRole;

@Service
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class AuthService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final AuthenticationManager authenticationManager;
	private final JwtTokenService jwtTokenService;

	public AuthService(
			UserRepository userRepository,
			PasswordEncoder passwordEncoder,
			AuthenticationManager authenticationManager,
			JwtTokenService jwtTokenService) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.authenticationManager = authenticationManager;
		this.jwtTokenService = jwtTokenService;
	}

	@Transactional
	public AuthResponse register(RegisterRequest request) {
		BcryptPasswordPolicy.validate(request.password());
		String email = normalizeEmail(request.email());
		if (userRepository.existsByEmailIgnoreCase(email)) {
			throw new UserAlreadyExistsException();
		}

		UserRole role = UserRole.valueOf(request.role().name());
		User user = new User(
				request.name().trim(),
				email,
				passwordEncoder.encode(request.password()),
				role);
		return createAuthResponse(userRepository.save(user));
	}

	@Transactional(readOnly = true)
	public AuthResponse login(LoginRequest request) {
		String email = normalizeEmail(request.email());
		authenticationManager.authenticate(
				new UsernamePasswordAuthenticationToken(email, request.password()));
		User user = userRepository.findByEmailIgnoreCase(email)
				.orElseThrow(() -> new IllegalStateException("Authenticated user was not found."));
		return createAuthResponse(user);
	}

	private AuthResponse createAuthResponse(User user) {
		return new AuthResponse(
				user.getId(),
				user.getName(),
				user.getEmail(),
				user.getRole(),
				jwtTokenService.createAccessToken(user.getEmail(), user.getRole()),
				"Bearer",
				jwtTokenService.getAccessTokenTtl().toSeconds());
	}

	private String normalizeEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}
}
