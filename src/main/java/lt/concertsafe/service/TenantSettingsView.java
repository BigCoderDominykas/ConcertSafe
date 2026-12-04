package lt.concertsafe.service;

import lt.concertsafe.domain.TenantSettings;

/** JSON shape of the tenant settings. */
public record TenantSettingsView(String tenantId, int maxSeatsPerReservation) {

	public static TenantSettingsView from(TenantSettings settings) {
		return new TenantSettingsView(settings.getTenantId(), settings.getMaxSeatsPerReservation());
	}

}
