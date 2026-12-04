package lt.concertsafe.service.rules;

import java.util.List;

/** What a customer is trying to reserve. Passed to every ReservationRule. */
public record ReservationAttempt(String tenantId, String concertId, String customerId, List<String> seatLabels) {
}
