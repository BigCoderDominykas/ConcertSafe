package lt.concertsafe.api;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import lt.concertsafe.service.ConcertService;
import lt.concertsafe.service.SeatView;

@RestController
public class ConcertController {

	private final ConcertService concertService;

	public ConcertController(ConcertService concertService) {
		this.concertService = concertService;
	}

	@GetMapping("/concerts/{concertId}/seats")
	public List<SeatView> getSeats(@RequestHeader(TenantHeader.NAME) String tenantId,
			@PathVariable String concertId) {
		return concertService.getSeats(tenantId, concertId);
	}

}
