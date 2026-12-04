package lt.concertsafe.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import lt.concertsafe.IntegrationTest;

/**
 * Each tenant has its own "max seats per reservation" setting (tenant-a: 4, tenant-b: 2).
 * Changing it for one tenant must change only that tenant's behaviour.
 */
class TenantSettingsTest extends IntegrationTest {

	@Test
	void sameThreeSeatRequestPassesForTenantAButNotForTenantB() throws Exception {
		reserve("customer-1", "concert-101", "A1", "A2", "A3").andExpect(status().isCreated());

		reserve("customer-b1", "concert-201", "B1", "B2", "B3")
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.status").value("RULE_VIOLATION"))
			.andExpect(jsonPath("$.message").value("At most 2 seats can be reserved at once."));
	}

	@Test
	void changingTenantASettingChangesOnlyTenantA() throws Exception {
		// Before: tenant-a allows 3 seats.
		reserve("customer-1", "concert-101", "A1", "A2", "A3").andExpect(status().isCreated());

		// admin-a lowers tenant-a's limit to 2.
		changeMaxSeats("admin-a", 2)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.tenantId").value("tenant-a"))
			.andExpect(jsonPath("$.maxSeatsPerReservation").value(2));

		// After: tenant-a rejects 3 seats ...
		reserve("customer-2", "concert-101", "A4", "A5", "A6").andExpect(status().isUnprocessableContent());

		// ... while tenant-b is unchanged: its setting is still 2 and a 2-seat request works.
		mockMvc.perform(get("/settings").header(HttpHeaders.AUTHORIZATION, bearer("admin-b")))
			.andExpect(jsonPath("$.maxSeatsPerReservation").value(2));
		reserve("customer-b1", "concert-201", "B1", "B2").andExpect(status().isCreated());
	}

	@Test
	void customerCannotChangeSettings() throws Exception {
		changeMaxSeats("customer-1", 10).andExpect(status().isForbidden());
	}

	@Test
	void settingOutsideAllowedRangeIsRejected() throws Exception {
		changeMaxSeats("admin-a", 0)
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.message").value("Max seats per reservation must be between 1 and 10."));
	}

	private ResultActions reserve(String username, String concertId, String... seats) throws Exception {
		String seatList = "\"" + String.join("\", \"", seats) + "\"";
		return mockMvc.perform(post("/reservations").header(HttpHeaders.AUTHORIZATION, bearer(username))
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"concertId\": \"" + concertId + "\", \"seatIds\": [" + seatList + "]}"));
	}

	private ResultActions changeMaxSeats(String username, int value) throws Exception {
		return mockMvc.perform(put("/settings").header(HttpHeaders.AUTHORIZATION, bearer(username))
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"maxSeatsPerReservation\": " + value + "}"));
	}

}
