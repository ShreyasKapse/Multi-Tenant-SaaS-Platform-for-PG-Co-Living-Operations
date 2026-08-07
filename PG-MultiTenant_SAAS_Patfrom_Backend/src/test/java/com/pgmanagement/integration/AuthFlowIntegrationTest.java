package com.pgmanagement.integration;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Full-context test hitting the real HTTP layer, security filter chain, and database —
 * requires the same running Postgres instance the app normally uses (same
 * application.properties as `mvn spring-boot:run`). Wrapped in @Transactional +
 * @Rollback so every test cleans up after itself automatically; no manual teardown
 * needed. If you'd rather not touch your dev database at all, point a
 * src/test/resources/application-test.properties at a disposable schema/DB and add
 * `@ActiveProfiles("test")` here.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@Transactional
@Rollback
class AuthFlowIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void fullAuthFlow_registerLoginAccessLogoutThenBlocked() throws Exception {

		String email = "flow-" + UUID.randomUUID() + "@example.com";

		String registerBody = """
				{
				  "fullName": "Flow Test User",
				  "email": "%s",
				  "mobile": "9876543210",
				  "password": "Secret@123",
				  "role": "OWNER"
				}
				""".formatted(email);

		// 1. Register
		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(registerBody))
				.andExpect(status().isCreated());

		// 2. Registering the same email again must be rejected
		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(registerBody))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message", containsString("already exists")));

		// 3. Login
		String loginBody = """
				{ "email": "%s", "password": "Secret@123" }
				""".formatted(email);

		String loginResponse = mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(loginBody))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").exists())
				.andReturn()
				.getResponse()
				.getContentAsString();

		String token = loginResponse.replaceAll(".*\"token\"\\s*:\\s*\"([^\"]+)\".*", "$1");

		// 4. Access a protected endpoint with the token
		mockMvc.perform(get("/api/auth/me")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.email").value(email));

		// 5. Logout
		mockMvc.perform(post("/api/auth/logout")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());

		// 6. The same token must now be rejected
		mockMvc.perform(get("/api/auth/me")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	@Test
	void registeringAsSuperAdmin_isRejected() throws Exception {

		String email = "admin-attempt-" + UUID.randomUUID() + "@example.com";

		String registerBody = """
				{
				  "fullName": "Sneaky Admin",
				  "email": "%s",
				  "mobile": "9876543211",
				  "password": "Secret@123",
				  "role": "SUPER_ADMIN"
				}
				""".formatted(email);

		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(registerBody))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message", containsString("cannot be self-registered")));
	}

	@Test
	void accessingProtectedEndpoint_withNoToken_isRejected() throws Exception {

		mockMvc.perform(get("/api/pg"))
				.andExpect(status().isForbidden());
	}
}
