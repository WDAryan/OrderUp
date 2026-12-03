package com.smartcanteen.auth;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.smartcanteen.user.UserRole;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtTokenService {

	private final SecretKey signingKey;
	private final Duration accessTokenTtl;

	public JwtTokenService(
			@Value("${smartcanteen.security.jwt.secret}") String secret,
			@Value("${smartcanteen.security.jwt.access-token-ttl:PT1H}") Duration accessTokenTtl) {
		byte[] keyBytes;
		try {
			keyBytes = Decoders.BASE64.decode(secret);
		}
		catch (io.jsonwebtoken.io.DecodingException exception) {
			throw new IllegalStateException("JWT_SECRET must be a valid Base64-encoded key.", exception);
		}

		if (keyBytes.length < 32) {
			throw new IllegalStateException("JWT_SECRET must contain at least 256 bits.");
		}
		if (accessTokenTtl.isZero() || accessTokenTtl.isNegative()) {
			throw new IllegalStateException("JWT access-token TTL must be positive.");
		}

		this.signingKey = Keys.hmacShaKeyFor(keyBytes);
		this.accessTokenTtl = accessTokenTtl;
	}

	public String createAccessToken(String email, UserRole role) {
		Instant issuedAt = Instant.now();
		return Jwts.builder()
				.subject(email)
				.claim("role", role.name())
				.issuedAt(Date.from(issuedAt))
				.expiration(Date.from(issuedAt.plus(accessTokenTtl)))
				.signWith(signingKey)
				.compact();
	}

	public String getSubject(String token) {
		return parseClaims(token).getSubject();
	}

	public Duration getAccessTokenTtl() {
		return accessTokenTtl;
	}

	private Claims parseClaims(String token) {
		return Jwts.parser()
				.verifyWith(signingKey)
				.build()
				.parseSignedClaims(token)
				.getPayload();
	}
}
