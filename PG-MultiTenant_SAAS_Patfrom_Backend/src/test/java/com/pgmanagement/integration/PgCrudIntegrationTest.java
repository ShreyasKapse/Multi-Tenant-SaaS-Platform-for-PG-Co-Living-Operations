package com.pgmanagement.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * See AuthFlowIntegrationTest for notes on running this against a real Postgres
 * instance and the @Transactional/@Rollback auto-cleanup approach.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@Transactional
@Rollback
class PgCrudIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	private String token;

	@BeforeEach
	void registerAndLogin() throws Exception {

		String email = "pgcrud-" + UUID.randomUUID() + "@example.com";

		String registerBody = """
				{
				  "fullName": "PG CRUD Test Owner",
				  "email": "%s",
				  "mobile": "9876543212",
				  "password": "Secret@123",
				  "role": "OWNER"
				}
				""".formatted(email);

		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(registerBody))
				.andExpect(status().isCreated());

		String loginBody = """
				{ "email": "%s", "password": "Secret@123" }
				""".formatted(email);

		String loginResponse = mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(loginBody))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();

		token = loginResponse.replaceAll(".*\"token\"\\s*:\\s*\"([^\"]+)\".*", "$1");
	}

	@Test
	void fullPgCrudFlow_createReadUpdateDelete() throws Exception {

		String createBody = """
				{
				  "name": "Sunrise PG",
				  "address": "12 MG Road",
				  "city": "Pune",
				  "state": "Maharashtra",
				  "pincode": "411001"
				}
				""";

		// Create
		mockMvc.perform(post("/api/pg")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(createBody))
				.andExpect(status().isOk());

		// Read (list) — find the id of what we just created
		String listResponse = mockMvc.perform(get("/api/pg")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].name").value("Sunrise PG"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		Long pgId = Long.valueOf(listResponse.replaceAll(".*?\"id\"\\s*:\\s*(\\d+).*", "$1"));

		// Read (by id)
		mockMvc.perform(get("/api/pg/" + pgId)
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.name").value("Sunrise PG"));

		// Update
		String updateBody = """
				{
				  "name": "Sunrise PG (Renamed)",
				  "address": "12 MG Road",
				  "city": "Pune",
				  "state": "Maharashtra",
				  "pincode": "411001"
				}
				""";

		mockMvc.perform(put("/api/pg/" + pgId)
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(updateBody))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/pg/" + pgId)
						.header("Authorization", "Bearer " + token))
				.andExpect(jsonPath("$.data.name").value("Sunrise PG (Renamed)"));

		// Delete
		mockMvc.perform(delete("/api/pg/" + pgId)
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());

		// Confirm gone
		mockMvc.perform(get("/api/pg/" + pgId)
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound());
	}

	@Test
	void anotherOwnersToken_cannotReadThisOwnersPg() throws Exception {

		// Create a PG as the first owner
		String createBody = """
				{
				  "name": "Private PG",
				  "address": "1 Secret St",
				  "city": "Mumbai",
				  "state": "Maharashtra",
				  "pincode": "400001"
				}
				""";

		mockMvc.perform(post("/api/pg")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(createBody))
				.andExpect(status().isOk());

		String listResponse = mockMvc.perform(get("/api/pg")
						.header("Authorization", "Bearer " + token))
				.andReturn()
				.getResponse()
				.getContentAsString();

		Long pgId = Long.valueOf(listResponse.replaceAll(".*\"id\"\\s*:\\s*(\\d+).*", "$1"));

		// Register + login as a second, unrelated owner
		String secondEmail = "pgcrud-second-" + UUID.randomUUID() + "@example.com";

		String secondRegisterBody = """
				{
				  "fullName": "Second Owner",
				  "email": "%s",
				  "mobile": "9876543213",
				  "password": "Secret@123",
				  "role": "OWNER"
				}
				""".formatted(secondEmail);

		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(secondRegisterBody))
				.andExpect(status().isCreated());

		String secondLoginResponse = mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "email": "%s", "password": "Secret@123" }
								""".formatted(secondEmail)))
				.andReturn()
				.getResponse()
				.getContentAsString();

		String secondToken = secondLoginResponse.replaceAll(".*\"token\"\\s*:\\s*\"([^\"]+)\".*", "$1");

		// The second owner must not be able to read the first owner's PG
		mockMvc.perform(get("/api/pg/" + pgId)
						.header("Authorization", "Bearer " + secondToken))
				.andExpect(status().isNotFound());
	}
}
