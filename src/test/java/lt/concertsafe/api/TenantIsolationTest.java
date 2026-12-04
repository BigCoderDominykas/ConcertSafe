package lt.concertsafe.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

import lt.concertsafe.IntegrationTest;
import lt.concertsafe.service.ReservationService;

/**
 * concert-101 belongs to tenant-a. A logged-in tenant-b user must not be able to read or change it,
 * even when they put tenant-a's ids into the request.
 */
class TenantIsolationTest extends IntegrationTest {

	@Autowired
	ReservationService reservationService;

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void otherTenantCannotReadSeats() throws Exception {
		mockMvc.perform(get("/concerts/concert-101/seats").header(HttpHeaders.AUTHORIZATION, bearer("customer-b1")))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.status").value("NOT_FOUND"))
			.andExpect(jsonPath("$.message").value("Concert concert-101 not found."));
	}

	@Test
	void otherTenantCannotReserveSeat() throws Exception {
		mockMvc.perform(post("/reservations").header(HttpHeaders.AUTHORIZATION, bearer("customer-b1"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"concertId": "concert-101", "seatIds": ["A9"]}
						"""))
			.andExpect(status().isNotFound());

		String a9 = jdbc.queryForObject("SELECT status FROM seats WHERE concert_id = 'concert-101' AND label = 'A9'",
				String.class);
		assertThat(a9).isEqualTo("AVAILABLE");
	}

	@Test
	void otherTenantCannotCancelReservation() throws Exception {
		Long reservationId = reservationService.reserve("tenant-a", "concert-101", "customer-1", List.of("A1"))
			.reservationId();

		mockMvc.perform(delete("/reservations/" + reservationId).header(HttpHeaders.AUTHORIZATION, bearer("admin-b")))
			.andExpect(status().isNotFound());

		String status = jdbc.queryForObject("SELECT status FROM reservations WHERE id = ?", String.class,
				reservationId);
		assertThat(status).isEqualTo("RESERVED");
	}

}
