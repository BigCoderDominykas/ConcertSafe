package lt.concertsafe.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import lt.concertsafe.IntegrationTest;

/** Login and token checks. */
class AuthenticationTest extends IntegrationTest {

	@Test
	void loginReturnsTokenWithTenantAndRole() throws Exception {
		mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"username": "admin-a", "password": "demo123"}
						"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.token").isNotEmpty())
			.andExpect(jsonPath("$.tenantId").value("tenant-a"))
			.andExpect(jsonPath("$.role").value("ADMIN"));
	}

	@Test
	void wrongPasswordIsRejected() throws Exception {
		mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"username": "admin-a", "password": "wrong"}
						"""))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.status").value("UNAUTHORIZED"));
	}

	@Test
	void requestWithoutTokenIsRejected() throws Exception {
		mockMvc.perform(get("/concerts/concert-101/seats"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.message").value("Missing, invalid or expired token."));
	}

	@Test
	void tamperedTokenIsRejected() throws Exception {
		// Changing even one character breaks the signature, so the server refuses the token.
		String token = bearer("customer-1");
		String tampered = token.substring(0, token.length() - 2) + (token.endsWith("A") ? "BB" : "AA");

		mockMvc.perform(get("/concerts/concert-101/seats").header(HttpHeaders.AUTHORIZATION, tampered))
			.andExpect(status().isUnauthorized());
	}

}
