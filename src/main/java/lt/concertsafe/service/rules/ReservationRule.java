package lt.concertsafe.service.rules;

import lt.concertsafe.domain.TenantSettings;

/**
 * One business rule that a reservation must satisfy, configured per tenant.
 *
 * ReservationService runs every Spring bean that implements this interface. To add a new rule
 * (e.g. "sales close 2 hours before the concert") you write one new class with @Component -
 * ReservationService and the existing rules do not change (Open/Closed principle).
 */
public interface ReservationRule {

	/** Throws ReservationRuleViolation if the attempt breaks the rule; returns normally otherwise. */
	void check(ReservationAttempt attempt, TenantSettings settings);

}
