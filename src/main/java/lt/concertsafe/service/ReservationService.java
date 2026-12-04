package lt.concertsafe.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lt.concertsafe.domain.Reservation;
import lt.concertsafe.domain.ReservationStatus;
import lt.concertsafe.domain.Role;
import lt.concertsafe.domain.Seat;
import lt.concertsafe.domain.TenantSettings;
import lt.concertsafe.repository.ConcertRepository;
import lt.concertsafe.repository.ReservationRepository;
import lt.concertsafe.repository.SeatRepository;
import lt.concertsafe.service.rules.ReservationAttempt;
import lt.concertsafe.service.rules.ReservationRule;

/**
 * Core module: reserves seats safely when many requests arrive at the same time.
 *
 * Every public method runs in one database transaction (@Transactional). If any exception is thrown,
 * the whole transaction is rolled back, so a failed request never leaves partial changes.
 */
@Service
public class ReservationService {

	private final ConcertRepository concertRepository;

	private final SeatRepository seatRepository;

	private final ReservationRepository reservationRepository;

	private final TenantSettingsService settingsService;

	// Spring injects every bean that implements ReservationRule (currently MaxSeatsPerReservationRule).
	private final List<ReservationRule> rules;

	public ReservationService(ConcertRepository concertRepository, SeatRepository seatRepository,
			ReservationRepository reservationRepository, TenantSettingsService settingsService,
			List<ReservationRule> rules) {
		this.concertRepository = concertRepository;
		this.seatRepository = seatRepository;
		this.reservationRepository = reservationRepository;
		this.settingsService = settingsService;
		this.rules = rules;
	}

	@Transactional
	public ReservationResult reserve(String tenantId, String concertId, String customerId, List<String> seatLabels) {
		// Step 1: basic input check.
		if (new HashSet<>(seatLabels).size() != seatLabels.size()) {
			throw new InvalidRequestException("The same seat is listed more than once.");
		}

		// Step 2 (rules 1 and 4): the concert must belong to the caller's tenant.
		// Another tenant's concert gets the same answer as a missing one, so nothing leaks.
		if (!concertRepository.existsByIdAndTenantId(concertId, tenantId)) {
			throw new NotFoundException("Concert " + concertId + " not found.");
		}

		// Step 2b: the tenant's own rules, configured in its settings (e.g. max seats per reservation).
		// Checked before locking, so a request that breaks a rule never waits for or holds a lock.
		TenantSettings settings = settingsService.getSettings(tenantId);
		ReservationAttempt attempt = new ReservationAttempt(tenantId, concertId, customerId, seatLabels);
		for (ReservationRule rule : rules) {
			rule.check(attempt, settings);
		}

		// Step 3: load and LOCK the requested seats. Concurrent requests for the same seats wait here.
		List<Seat> seats = seatRepository.findAndLockSeats(tenantId, concertId, seatLabels);

		// Step 4: every requested seat must exist.
		Set<String> foundLabels = new HashSet<>();
		for (Seat seat : seats) {
			foundLabels.add(seat.getLabel());
		}
		for (String label : seatLabels) {
			if (!foundLabels.contains(label)) {
				throw new NotFoundException("Seat " + label + " not found.");
			}
		}

		// Step 5 (rules 2 and 3): every seat must still be free, otherwise nothing is reserved.
		for (Seat seat : seats) {
			if (!seat.isAvailable()) {
				throw new SeatConflictException("Seat " + seat.getLabel() + " is no longer available.");
			}
		}

		// Step 6: all checks passed - mark the seats and save the reservation.
		for (Seat seat : seats) {
			seat.reserve();
		}
		Reservation reservation = new Reservation(tenantId, concertId, customerId, seats);
		reservationRepository.save(reservation);

		return ReservationResult.from(reservation);
	}

	/**
	 * Cancels a reservation. A CUSTOMER may cancel only their own reservations,
	 * an ADMIN may cancel any reservation of their tenant.
	 */
	@Transactional
	public ReservationResult cancel(String tenantId, Long reservationId, String requestedBy, Role requesterRole) {
		Reservation reservation = reservationRepository.findByIdAndTenantId(reservationId, tenantId)
			.orElseThrow(() -> new NotFoundException("Reservation " + reservationId + " not found."));

		// Someone else's reservation gets the same answer as a missing one, so nothing leaks.
		boolean ownReservation = reservation.getCustomerId().equals(requestedBy);
		if (requesterRole != Role.ADMIN && !ownReservation) {
			throw new NotFoundException("Reservation " + reservationId + " not found.");
		}

		if (reservation.getStatus() == ReservationStatus.CANCELLED) {
			throw new SeatConflictException("Reservation " + reservationId + " is already cancelled.");
		}

		reservation.cancel();
		return ReservationResult.from(reservation);
	}

	/** All reservations of one tenant, newest last. Only admins can call this (see SecurityConfig). */
	@Transactional(readOnly = true)
	public List<ReservationResult> listReservations(String tenantId) {
		return reservationRepository.findByTenantIdOrderById(tenantId)
			.stream()
			.map(ReservationResult::from)
			.toList();
	}

}
