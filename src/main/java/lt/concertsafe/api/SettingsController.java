package lt.concertsafe.api;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lt.concertsafe.security.CurrentUser;
import lt.concertsafe.service.TenantSettingsService;
import lt.concertsafe.service.TenantSettingsView;

/**
 * Settings of the caller's own tenant. There is no tenant id in the URL - it always comes from the token,
 * so an admin can only ever see or change their own organization's settings.
 * GET: any logged-in user. PUT: ADMIN only (rule in SecurityConfig).
 */
@RestController
public class SettingsController {

	private final TenantSettingsService settingsService;

	public SettingsController(TenantSettingsService settingsService) {
		this.settingsService = settingsService;
	}

	@GetMapping("/settings")
	public TenantSettingsView getSettings(@AuthenticationPrincipal Jwt token) {
		return TenantSettingsView.from(settingsService.getSettings(CurrentUser.from(token).tenantId()));
	}

	@PutMapping("/settings")
	public TenantSettingsView changeSettings(@AuthenticationPrincipal Jwt token,
			@Valid @RequestBody SettingsRequest request) {
		return settingsService.changeMaxSeatsPerReservation(CurrentUser.from(token).tenantId(),
				request.maxSeatsPerReservation());
	}

}
