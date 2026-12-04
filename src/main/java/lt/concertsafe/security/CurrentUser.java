package lt.concertsafe.security;

import org.springframework.security.oauth2.jwt.Jwt;

import lt.concertsafe.domain.Role;

/**
 * Who is calling the API, read from the verified JWT of the current request.
 * Nothing is remembered between requests: every request carries its own token.
 */
public record CurrentUser(String username, String tenantId, Role role) {

	public static CurrentUser from(Jwt jwt) {
		return new CurrentUser(jwt.getSubject(), jwt.getClaimAsString(TokenService.TENANT_CLAIM),
				Role.valueOf(jwt.getClaimAsString(TokenService.ROLE_CLAIM)));
	}

	public boolean isAdmin() {
		return role == Role.ADMIN;
	}

}
