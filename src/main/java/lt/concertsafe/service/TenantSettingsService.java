package lt.concertsafe.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lt.concertsafe.domain.TenantSettings;
import lt.concertsafe.repository.TenantSettingsRepository;

@Service
public class TenantSettingsService {

	private final TenantSettingsRepository settingsRepository;

	public TenantSettingsService(TenantSettingsRepository settingsRepository) {
		this.settingsRepository = settingsRepository;
	}

	/** Settings of one tenant. Every tenant gets a row from the Flyway migration. */
	@Transactional(readOnly = true)
	public TenantSettings getSettings(String tenantId) {
		return settingsRepository.findById(tenantId)
			.orElseThrow(() -> new IllegalStateException("No settings for tenant " + tenantId));
	}

	/** Changes the limit only for the given tenant - other tenants keep their own value. */
	@Transactional
	public TenantSettingsView changeMaxSeatsPerReservation(String tenantId, int maxSeats) {
		TenantSettings settings = getSettings(tenantId);
		try {
			settings.changeMaxSeatsPerReservation(maxSeats);
		}
		catch (IllegalArgumentException e) {
			throw new InvalidRequestException(e.getMessage());
		}
		return TenantSettingsView.from(settings);
	}

}
