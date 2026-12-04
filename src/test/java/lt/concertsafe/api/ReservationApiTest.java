package lt.concertsafe.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import lt.concertsafe.IntegrationTest;

/** Checks the HTTP layer: status codes and JSON bodies, with a logged-in tenant-a customer. */
class ReservationApiTest extends IntegrationTest {

	@Test
	void listsSeatsOfOwnConcert() throws Exception {
		mockMvc.perform(get("/concerts/concert-101/seats").header(HttpHeaders.AUTHORIZATION, bearer("customer-1")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(10))
			.andExpect(jsonPath("$[0].seatId").value("A1"))
			.andExpect(jsonPath("$[0].status").value("AVAILABLE"));
	}

	@Test
	void returns201ThenConflictForSameSeat() throws Exception {
		reserve("customer-25", """
				{"concertId": "concert-101", "seatIds": ["A1", "A2"]}
				""")
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.status").value("RESERVED"))
			.andExpect(jsonPath("$.seatIds[0]").value("A1"))
			.andExpect(jsonPath("$.seatIds[1]").value("A2"));

		reserve("customer-26", """
				{"concertId": "concert-101", "seatIds": ["A1"]}
				""")
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.status").value("CONFLICT"))
			.andExpect(jsonPath("$.message").value("Seat A1 is no longer available."));
	}

	@Test
	void returns404ForUnknownSeat() throws Exception {
		reserve("customer-40", """
				{"concertId": "concert-101", "seatIds": ["A9", "A10", "A11"]}
				""")
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.message").value("Seat A11 not found."));
	}

	@Test
	void returns400ForEmptySeatList() throws Exception {
		reserve("customer-40", """
				{"concertId": "concert-101", "seatIds": []}
				""")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.status").value("BAD_REQUEST"));
	}

	private ResultActions reserve(String username, String json) throws Exception {
		return mockMvc.perform(post("/reservations").header(HttpHeaders.AUTHORIZATION, bearer(username))
			.contentType(MediaType.APPLICATION_JSON)
			.content(json));
	}

}
