package lt.concertsafe.security;

import lt.concertsafe.domain.Role;

/** Response of POST /auth/login. */
public record LoginResult(String token, String tenantId, Role role, long expiresInSeconds) {
}
