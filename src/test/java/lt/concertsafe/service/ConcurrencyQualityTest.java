package lt.concertsafe.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import lt.concertsafe.IntegrationTest;

/**
 * Quality attribute from the stage I design: data integrity under concurrent reservations.
 *
 * Success criterion (design document, section 4): when N requests try to reserve the same free seat at the same
 * moment, exactly 1 succeeds, N-1 get a conflict, and the database holds exactly one active reservation for it.
 * Each N is repeated in 3 rounds from clean data, so the result must be stable, not lucky.
 */
class ConcurrencyQualityTest extends IntegrationTest {

	private static final int ROUNDS = 3;

	@Autowired
	ReservationService reservationService;

	@Autowired
	JdbcTemplate jdbc;

	@ParameterizedTest(name = "{0} concurrent requests for one seat, {1} rounds")
	@ValueSource(ints = { 20, 100, 200 })
	void exactlyOneOfManyConcurrentRequestsWins(int requests) throws InterruptedException {
		for (int round = 1; round <= ROUNDS; round++) {
			resetData();

			RoundResult result = reserveSameSeatConcurrently("A1", requests);

			assertThat(result.successes()).as("round %d successes", round).isEqualTo(1);
			assertThat(result.conflicts()).as("round %d conflicts", round).isEqualTo(requests - 1);
			assertThat(result.otherErrors()).as("round %d other errors", round).isZero();
			assertThat(activeReservationsForSeat("A1")).as("round %d active reservations of A1", round).isEqualTo(1);
			assertThat(maxActiveReservationsOfAnySeat()).as("round %d max per seat", round).isEqualTo(1);
		}
	}

	private RoundResult reserveSameSeatConcurrently(String seat, int requests) throws InterruptedException {
		ExecutorService pool = Executors.newFixedThreadPool(requests);
		CountDownLatch startSignal = new CountDownLatch(1);
		AtomicInteger successes = new AtomicInteger();
		AtomicInteger conflicts = new AtomicInteger();
		AtomicInteger otherErrors = new AtomicInteger();

		for (int i = 1; i <= requests; i++) {
			String customerId = "customer-" + i;
			pool.submit(() -> {
				try {
					startSignal.await(); // all threads start together
					reservationService.reserve("tenant-a", "concert-101", customerId, List.of(seat));
					successes.incrementAndGet();
				}
				catch (SeatConflictException e) {
					conflicts.incrementAndGet();
				}
				catch (Exception e) {
					otherErrors.incrementAndGet(); // e.g. a deadlock or database error - must never happen
				}
			});
		}
		startSignal.countDown();
		pool.shutdown();
		assertThat(pool.awaitTermination(60, TimeUnit.SECONDS)).isTrue();
		return new RoundResult(successes.get(), conflicts.get(), otherErrors.get());
	}

	private record RoundResult(int successes, int conflicts, int otherErrors) {
	}

	private void resetData() {
		jdbc.update("DELETE FROM reservation_seats");
		jdbc.update("DELETE FROM reservations");
		jdbc.update("UPDATE seats SET status = 'AVAILABLE'");
	}

	private int activeReservationsForSeat(String label) {
		return jdbc.queryForObject("""
				SELECT count(*) FROM reservation_seats rs JOIN seats s ON s.id = rs.seat_id
				WHERE s.concert_id = 'concert-101' AND s.label = ? AND rs.active
				""", Integer.class, label);
	}

	private int maxActiveReservationsOfAnySeat() {
		return jdbc.queryForObject("""
				SELECT coalesce(max(cnt), 0) FROM
				  (SELECT count(*) AS cnt FROM reservation_seats WHERE active GROUP BY seat_id) per_seat
				""", Integer.class);
	}

}
