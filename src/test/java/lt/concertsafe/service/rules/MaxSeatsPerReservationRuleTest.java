package lt.concertsafe.service.rules;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

import lt.concertsafe.domain.TenantSettings;

/** Plain unit test: no Spring, no database - a rule is just a small class. */
class MaxSeatsPerReservationRuleTest {

	private final MaxSeatsPerReservationRule rule = new MaxSeatsPerReservationRule();

	@Test
	void allowsExactlyTheLimit() {
		assertThatCode(() -> rule.check(attempt("A1", "A2"), new TenantSettings("tenant-x", 2)))
			.doesNotThrowAnyException();
	}

	@Test
	void rejectsOneMoreThanTheLimit() {
		assertThatThrownBy(() -> rule.check(attempt("A1", "A2", "A3"), new TenantSettings("tenant-x", 2)))
			.isInstanceOf(ReservationRuleViolation.class)
			.hasMessage("At most 2 seats can be reserved at once.");
	}

	private ReservationAttempt attempt(String... seats) {
		return new ReservationAttempt("tenant-x", "concert-x", "customer-x", List.of(seats));
	}

}
