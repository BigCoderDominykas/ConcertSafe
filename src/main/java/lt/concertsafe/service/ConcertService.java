package lt.concertsafe.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lt.concertsafe.repository.ConcertRepository;
import lt.concertsafe.repository.SeatRepository;

@Service
public class ConcertService {

	private final ConcertRepository concertRepository;

	private final SeatRepository seatRepository;

	public ConcertService(ConcertRepository concertRepository, SeatRepository seatRepository) {
		this.concertRepository = concertRepository;
		this.seatRepository = seatRepository;
	}

	@Transactional(readOnly = true)
	public List<SeatView> getSeats(String tenantId, String concertId) {
		if (!concertRepository.existsByIdAndTenantId(concertId, tenantId)) {
			throw new NotFoundException("Concert " + concertId + " not found.");
		}
		return seatRepository.findByTenantIdAndConcertIdOrderById(tenantId, concertId)
			.stream()
			.map(SeatView::from)
			.toList();
	}

}
