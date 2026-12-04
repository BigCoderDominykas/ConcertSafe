package lt.concertsafe.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import lt.concertsafe.IntegrationTest;
import lt.concertsafe.domain.ReservationStatus;
import lt.concertsafe.domain.Role;

/** Tests of the core module (ReservationService) against a real PostgreSQL database. */
class ReservationServiceTest extends IntegrationTest {

	@Autowired
	ReservationService reservationService;

	@Autowired
	JdbcTemplate jdbc;

	// Normal case: free seats A1 and A2 are reserved.
	@Test
	void reservesFreeSeats() {
		ReservationResult result = reservationService.reserve("tenant-a", "concert-101", "customer-25",
				List.of("A1", "A2"));

		assertThat(result.reservationId()).isNotNull();
		assertThat(result.status()).isEqualTo(ReservationStatus.RESERVED);
		assertThat(result.seatIds()).containsExactly("A1", "A2");
		assertThat(seatStatus("A1")).isEqualTo("RESERVED");
		assertThat(seatStatus("A2")).isEqualTo("RESERVED");
	}

	// Conflict case: 20 requests for the same seat at the same moment - exactly one wins.
	@Test
	void onlyOneOfTwentyConcurrentRequestsGetsTheSeat() throws InterruptedException {
		int requests = 20;
		ExecutorService pool = Executors.newFixedThreadPool(requests);
		CountDownLatch startSignal = new CountDownLatch(1);
		AtomicInteger successes = new AtomicInteger();
		AtomicInteger conflicts = new AtomicInteger();

		for (int i = 1; i <= requests; i++) {
			String customerId = "customer-" + i;
			pool.submit(() -> {
				try {
					startSignal.await(); // all threads wait here and start together
					reservationService.reserve("tenant-a", "concert-101", customerId, List.of("A1"));
					successes.incrementAndGet();
				}
				catch (SeatConflictException e) {
					conflicts.incrementAndGet();
				}
				catch (InterruptedException e) {
					Thread.currentThread().interrupt();
				}
			});
		}
		startSignal.countDown();
		pool.shutdown();
		assertThat(pool.awaitTermination(30, TimeUnit.SECONDS)).isTrue();

		assertThat(successes.get()).isEqualTo(1);
		assertThat(conflicts.get()).isEqualTo(19);
		assertThat(activeReservationsForSeat("A1")).isEqualTo(1);
	}

	// Error case: A3 does not exist, so nothing is reserved - A1 and A2 stay free (all or nothing).
	@Test
	void rejectsWholeRequestWhenOneSeatDoesNotExist() {
		assertThatThrownBy(() -> reservationService.reserve("tenant-a", "concert-101", "customer-25",
				List.of("A1", "A2", "A99")))
			.isInstanceOf(NotFoundException.class)
			.hasMessage("Seat A99 not found.");

		assertThat(seatStatus("A1")).isEqualTo("AVAILABLE");
		assertThat(seatStatus("A2")).isEqualTo("AVAILABLE");
		assertThat(reservationCount()).isZero();
	}

	// Conflict case: A3 is already taken, so A1 and A2 are not reserved either.
	@Test
	void rejectsWholeRequestWhenOneSeatIsAlreadyReserved() {
		reservationService.reserve("tenant-a", "concert-101", "customer-1", List.of("A3"));

		assertThatThrownBy(() -> reservationService.reserve("tenant-a", "concert-101", "customer-25",
				List.of("A1", "A2", "A3")))
			.isInstanceOf(SeatConflictException.class)
			.hasMessage("Seat A3 is no longer available.");

		assertThat(seatStatus("A1")).isEqualTo("AVAILABLE");
		assertThat(seatStatus("A2")).isEqualTo("AVAILABLE");
		assertThat(reservationCount()).isEqualTo(1);
	}

	@Test
	void cancellingFreesTheSeatsForSomeoneElse() {
		ReservationResult first = reservationService.reserve("tenant-a", "concert-101", "customer-1",
				List.of("A1"));

		ReservationResult cancelled = reservationService.cancel("tenant-a", first.reservationId(), "customer-1",
				Role.CUSTOMER);
		ReservationResult second = reservationService.reserve("tenant-a", "concert-101", "customer-2",
				List.of("A1"));

		assertThat(cancelled.status()).isEqualTo(ReservationStatus.CANCELLED);
		assertThat(second.status()).isEqualTo(ReservationStatus.RESERVED);
		assertThat(activeReservationsForSeat("A1")).isEqualTo(1);
	}

	@Test
	void rejectsDuplicateSeatsInOneRequest() {
		assertThatThrownBy(() -> reservationService.reserve("tenant-a", "concert-101", "customer-25",
				List.of("A1", "A1")))
			.isInstanceOf(InvalidRequestException.class);
	}

	private String seatStatus(String label) {
		return jdbc.queryForObject("SELECT status FROM seats WHERE concert_id = 'concert-101' AND label = ?",
				String.class, label);
	}

	private int activeReservationsForSeat(String label) {
		return jdbc.queryForObject("""
				SELECT count(*) FROM reservation_seats rs
				JOIN seats s ON s.id = rs.seat_id
				WHERE s.concert_id = 'concert-101' AND s.label = ? AND rs.active
				""", Integer.class, label);
	}

	private int reservationCount() {
		return jdbc.queryForObject("SELECT count(*) FROM reservations", Integer.class);
	}

}
