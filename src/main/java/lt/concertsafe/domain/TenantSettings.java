package lt.concertsafe.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Settings that one tenant (organizer) chooses for itself. */
@Entity
@Table(name = "tenant_settings")
public class TenantSettings {

	public static final int MIN_SEATS = 1;

	public static final int MAX_SEATS = 10;

	@Id
	private String tenantId;

	private int maxSeatsPerReservation;

	protected TenantSettings() {
		// required by JPA
	}

	/** Constructor for unit tests of the rules. */
	public TenantSettings(String tenantId, int maxSeatsPerReservation) {
		this.tenantId = tenantId;
		changeMaxSeatsPerReservation(maxSeatsPerReservation);
	}

	public void changeMaxSeatsPerReservation(int maxSeats) {
		if (maxSeats < MIN_SEATS || maxSeats > MAX_SEATS) {
			throw new IllegalArgumentException(
					"Max seats per reservation must be between " + MIN_SEATS + " and " + MAX_SEATS + ".");
		}
		this.maxSeatsPerReservation = maxSeats;
	}

	public String getTenantId() {
		return tenantId;
	}

	public int getMaxSeatsPerReservation() {
		return maxSeatsPerReservation;
	}

}
