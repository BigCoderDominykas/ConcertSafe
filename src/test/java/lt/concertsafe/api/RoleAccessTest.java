package lt.concertsafe.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;

import lt.concertsafe.IntegrationTest;
import lt.concertsafe.service.ReservationService;

/** What the server allows to ADMIN vs CUSTOMER, and that customers can only touch their own reservations. */
class RoleAccessTest extends IntegrationTest {

	@Autowired
	ReservationService reservationService;

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void adminCanListAllReservationsOfOwnTenant() throws Exception {
		reserve("customer-1", "A1");
		reserve("customer-2", "A2");

		mockMvc.perform(get("/reservations").header(HttpHeaders.AUTHORIZATION, bearer("admin-a")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(2))
			.andExpect(jsonPath("$[0].customerId").value("customer-1"))
			.andExpect(jsonPath("$[1].customerId").value("customer-2"));
	}

	@Test
	void customerCannotListAllReservations() throws Exception {
		mockMvc.perform(get("/reservations").header(HttpHeaders.AUTHORIZATION, bearer("customer-1")))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.status").value("FORBIDDEN"));
	}

	@Test
	void otherTenantsAdminSeesNoneOfTheseReservations() throws Exception {
		reserve("customer-1", "A1");

		mockMvc.perform(get("/reservations").header(HttpHeaders.AUTHORIZATION, bearer("admin-b")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void customerCanCancelOwnReservation() throws Exception {
		Long id = reserve("customer-1", "A1");

		mockMvc.perform(delete("/reservations/" + id).header(HttpHeaders.AUTHORIZATION, bearer("customer-1")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("CANCELLED"));
	}

	@Test
	void customerCannotCancelSomeoneElsesReservation() throws Exception {
		Long id = reserve("customer-1", "A1");

		mockMvc.perform(delete("/reservations/" + id).header(HttpHeaders.AUTHORIZATION, bearer("customer-2")))
			.andExpect(status().isNotFound());

		assertThat(reservationStatus(id)).isEqualTo("RESERVED");
	}

	@Test
	void adminCanCancelCustomersReservation() throws Exception {
		Long id = reserve("customer-1", "A1");

		mockMvc.perform(delete("/reservations/" + id).header(HttpHeaders.AUTHORIZATION, bearer("admin-a")))
			.andExpect(status().isOk());

		assertThat(reservationStatus(id)).isEqualTo("CANCELLED");
	}

	private Long reserve(String customer, String seat) {
		return reservationService.reserve("tenant-a", "concert-101", customer, List.of(seat)).reservationId();
	}

	private String reservationStatus(Long id) {
		return jdbc.queryForObject("SELECT status FROM reservations WHERE id = ?", String.class, id);
	}

}
