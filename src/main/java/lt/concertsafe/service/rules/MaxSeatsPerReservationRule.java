package lt.concertsafe.service.rules;

import org.springframework.stereotype.Component;

import lt.concertsafe.domain.TenantSettings;

/** A reservation may contain at most the number of seats the tenant allows. */
@Component
public class MaxSeatsPerReservationRule implements ReservationRule {

	@Override
	public void check(ReservationAttempt attempt, TenantSettings settings) {
		int limit = settings.getMaxSeatsPerReservation();
		if (attempt.seatLabels().size() > limit) {
			throw new ReservationRuleViolation("At most " + limit + " seats can be reserved at once.");
		}
	}

}
