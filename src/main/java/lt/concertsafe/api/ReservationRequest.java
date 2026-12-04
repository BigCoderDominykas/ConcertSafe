package lt.concertsafe.api;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

/** JSON body of POST /reservations. Tenant and customer come from the login token, not from the body. */
public record ReservationRequest(
		@NotBlank String concertId,
		@NotEmpty List<@NotBlank String> seatIds) {
}
