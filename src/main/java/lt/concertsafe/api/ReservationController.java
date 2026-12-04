package lt.concertsafe.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lt.concertsafe.security.CurrentUser;
import lt.concertsafe.service.ReservationResult;
import lt.concertsafe.service.ReservationService;

/**
 * The tenant and the customer are taken from the verified token, never from the request body,
 * so a user cannot act for another tenant or another customer by changing ids in the request.
 */
@RestController
public class ReservationController {

	private final ReservationService reservationService;

	public ReservationController(ReservationService reservationService) {
		this.reservationService = reservationService;
	}

	@PostMapping("/reservations")
	@ResponseStatus(HttpStatus.CREATED)
	public ReservationResult reserve(@AuthenticationPrincipal Jwt token,
			@Valid @RequestBody ReservationRequest request) {
		CurrentUser user = CurrentUser.from(token);
		return reservationService.reserve(user.tenantId(), request.concertId(), user.username(), request.seatIds());
	}

	/** Admin only - the rule is in SecurityConfig, customers get 403. */
	@GetMapping("/reservations")
	public List<ReservationResult> listReservations(@AuthenticationPrincipal Jwt token) {
		return reservationService.listReservations(CurrentUser.from(token).tenantId());
	}

	@DeleteMapping("/reservations/{reservationId}")
	public ReservationResult cancel(@AuthenticationPrincipal Jwt token, @PathVariable Long reservationId) {
		CurrentUser user = CurrentUser.from(token);
		return reservationService.cancel(user.tenantId(), reservationId, user.username(), user.role());
	}

}
