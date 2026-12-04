package lt.concertsafe.service.rules;

/** The reservation breaks one of the tenant's rules. Mapped to HTTP 422. */
public class ReservationRuleViolation extends RuntimeException {

	public ReservationRuleViolation(String message) {
		super(message);
	}

}
