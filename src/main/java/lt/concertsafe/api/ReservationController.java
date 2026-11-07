package lt.concertsafe.api;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lt.concertsafe.service.ReservationResult;
import lt.concertsafe.service.ReservationService;

@RestController
public class ReservationController {

	private final ReservationService reservationService;

	public ReservationController(ReservationService reservationService) {
		this.reservationService = reservationService;
	}

	@PostMapping("/reservations")
	@ResponseStatus(HttpStatus.CREATED)
	public ReservationResult reserve(@RequestHeader(TenantHeader.NAME) String tenantId,
			@Valid @RequestBody ReservationRequest request) {
		return reservationService.reserve(tenantId, request.concertId(), request.customerId(), request.seatIds());
	}

	@DeleteMapping("/reservations/{reservationId}")
	public ReservationResult cancel(@RequestHeader(TenantHeader.NAME) String tenantId,
			@PathVariable Long reservationId) {
		return reservationService.cancel(tenantId, reservationId);
	}

}
