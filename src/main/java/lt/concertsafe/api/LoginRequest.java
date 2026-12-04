package lt.concertsafe.api;

import jakarta.validation.constraints.NotBlank;

/** JSON body of POST /auth/login. */
public record LoginRequest(@NotBlank String username, @NotBlank String password) {
}
