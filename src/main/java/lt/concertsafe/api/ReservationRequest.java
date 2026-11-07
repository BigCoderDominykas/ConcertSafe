package lt.concertsafe.api;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

/** JSON body of POST /reservations. The tenant comes from the X-Tenant-Id header, not from the body. */
public record ReservationRequest(
		@NotBlank String concertId,
		@NotBlank String customerId,
		@NotEmpty List<@NotBlank String> seatIds) {
}
