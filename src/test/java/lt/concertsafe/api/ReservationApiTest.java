package lt.concertsafe.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import lt.concertsafe.IntegrationTest;

/** Checks the HTTP layer: status codes and JSON bodies. */
class ReservationApiTest extends IntegrationTest {

	@Autowired
	MockMvc mockMvc;

	@Test
	void listsSeatsOfOwnConcert() throws Exception {
		mockMvc.perform(get("/concerts/concert-101/seats").header("X-Tenant-Id", "tenant-a"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(10))
			.andExpect(jsonPath("$[0].seatId").value("A1"))
			.andExpect(jsonPath("$[0].status").value("AVAILABLE"));
	}

	@Test
	void returns201ThenConflictForSameSeat() throws Exception {
		reserve("tenant-a", """
				{"concertId": "concert-101", "customerId": "customer-25", "seatIds": ["A1", "A2"]}
				""")
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.status").value("RESERVED"))
			.andExpect(jsonPath("$.seatIds[0]").value("A1"))
			.andExpect(jsonPath("$.seatIds[1]").value("A2"));

		reserve("tenant-a", """
				{"concertId": "concert-101", "customerId": "customer-26", "seatIds": ["A1"]}
				""")
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.status").value("CONFLICT"))
			.andExpect(jsonPath("$.message").value("Seat A1 is no longer available."));
	}

	@Test
	void returns404ForUnknownSeat() throws Exception {
		reserve("tenant-a", """
				{"concertId": "concert-101", "customerId": "customer-40", "seatIds": ["A9", "A10", "A11"]}
				""")
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.message").value("Seat A11 not found."));
	}

	@Test
	void returns400ForEmptySeatList() throws Exception {
		reserve("tenant-a", """
				{"concertId": "concert-101", "customerId": "customer-40", "seatIds": []}
				""")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.status").value("BAD_REQUEST"));
	}

	@Test
	void returns400WithoutTenantHeader() throws Exception {
		mockMvc.perform(get("/concerts/concert-101/seats"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.message").value("Missing header X-Tenant-Id."));
	}

	private ResultActions reserve(String tenantId, String json) throws Exception {
		return mockMvc.perform(post("/reservations").header("X-Tenant-Id", tenantId)
			.contentType(MediaType.APPLICATION_JSON)
			.content(json));
	}

}
