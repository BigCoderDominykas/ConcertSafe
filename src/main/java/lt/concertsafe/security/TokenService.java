package lt.concertsafe.security;

import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import lt.concertsafe.domain.User;

/** Creates signed JWT tokens after a successful login. */
@Service
public class TokenService {

	public static final String TENANT_CLAIM = "tenant";

	public static final String ROLE_CLAIM = "role";

	private final JwtEncoder jwtEncoder;

	private final Duration tokenLifetime;

	public TokenService(JwtEncoder jwtEncoder, @Value("${concertsafe.jwt.ttl}") Duration tokenLifetime) {
		this.jwtEncoder = jwtEncoder;
		this.tokenLifetime = tokenLifetime;
	}

	public String createToken(User user) {
		Instant now = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
			.issuer("concertsafe")
			.subject(user.getUsername())
			.claim(TENANT_CLAIM, user.getTenantId())
			.claim(ROLE_CLAIM, user.getRole().name())
			.issuedAt(now)
			.expiresAt(now.plus(tokenLifetime))
			.build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
	}

	public Duration getTokenLifetime() {
		return tokenLifetime;
	}

}
