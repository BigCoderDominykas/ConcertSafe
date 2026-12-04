package lt.concertsafe.api;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import lt.concertsafe.security.CurrentUser;
import lt.concertsafe.service.ConcertService;
import lt.concertsafe.service.SeatView;

@RestController
public class ConcertController {

	private final ConcertService concertService;

	public ConcertController(ConcertService concertService) {
		this.concertService = concertService;
	}

	@GetMapping("/concerts/{concertId}/seats")
	public List<SeatView> getSeats(@AuthenticationPrincipal Jwt token, @PathVariable String concertId) {
		CurrentUser user = CurrentUser.from(token);
		return concertService.getSeats(user.tenantId(), concertId);
	}

}
