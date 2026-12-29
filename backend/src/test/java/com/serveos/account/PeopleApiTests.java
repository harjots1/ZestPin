package com.serveos.account;

import static com.serveos.TestUsers.ownerOf;
import static com.serveos.TestUsers.signedInAs;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.serveos.TestDatabase;
import com.serveos.restaurant.Restaurant;
import com.serveos.restaurant.RestaurantRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabase.class)
@Transactional
class PeopleApiTests {

	private static final String PASSWORD = "made-up test password";

	@Autowired
	MockMvc mvc;

	@Autowired
	AccountRepository accounts;

	@Autowired
	RestaurantRepository restaurants;

	@Autowired
	JdbcClient jdbc;

	private Long restaurantId;

	private String home;

	@BeforeEach
	void addRestaurant() {
		restaurantId = restaurants.save(new Restaurant("Test Restaurant")).getId();
		home = "/api/restaurants/" + restaurantId;
	}

	@Test
	void letsAnInvitedManagerJoinOnce() throws Exception {
		String token = invite("MANAGER");
		look(token).andExpect(status().isOk())
			.andExpect(jsonPath("$.restaurantName").value("Test Restaurant"))
			.andExpect(jsonPath("$.role").value("MANAGER"));

		join(token, "manager@example.com").andExpect(status().isCreated());

		Account manager = accounts.findByEmail("manager@example.com").orElseThrow();
		assertThat(manager.getRole()).isEqualTo(Role.MANAGER);
		assertThat(manager.getRestaurant().getId()).isEqualTo(restaurantId);
		join(token, "second@example.com").andExpect(status().isGone());
		look(token).andExpect(status().isGone());
	}

	@Test
	void savesOnlyAHashOfTheToken() throws Exception {
		String token = invite("STAFF");

		String saved = jdbc.sql("SELECT token_hash FROM invites WHERE restaurant_id = :id")
			.param("id", restaurantId)
			.query(String.class)
			.single();
		assertThat(saved).hasSize(64).isNotEqualTo(token);
		mvc.perform(get(home + "/invites").with(ownerOf(restaurantId)))
			.andExpect(jsonPath("$[0].role").value("STAFF"))
			.andExpect(jsonPath("$[0].token").doesNotExist());
	}

	@Test
	void refusesExpiredCanceledAndMadeUpInvites() throws Exception {
		String expired = invite("STAFF");
		jdbc.sql("UPDATE invites SET expires_at = now() - interval '1 minute'").update();
		join(expired, "staff@example.com").andExpect(status().isGone());

		String canceled = invite("STAFF");
		Integer id = JsonPath.read(mvc.perform(get(home + "/invites").with(ownerOf(restaurantId)))
			.andReturn()
			.getResponse()
			.getContentAsString(), "$[0].id");
		mvc.perform(delete(home + "/invites/" + id).with(ownerOf(restaurantId))).andExpect(status().isNoContent());
		join(canceled, "staff@example.com").andExpect(status().isGone());

		join("made up", "staff@example.com").andExpect(status().isGone());
	}

	@Test
	void keepsTheInviteWhenJoiningFails() throws Exception {
		String token = invite("STAFF");

		send("/api/auth/join", """
				{"token": "%s", "email": "staff@example.com", "password": "short"}
				""".formatted(token)).andExpect(status().isBadRequest());
		join(token, "staff@example.com").andExpect(status().isCreated());
	}

	@Test
	void onlyOwnersManagePeopleAndNobodyInvitesAnOwner() throws Exception {
		for (Role role : new Role[] { Role.MANAGER, Role.STAFF }) {
			mvc.perform(get(home + "/people").with(signedInAs(role, restaurantId))).andExpect(status().isForbidden());
			mvc.perform(get(home + "/invites").with(signedInAs(role, restaurantId))).andExpect(status().isForbidden());
			invite(role, "STAFF").andExpect(status().isForbidden());
		}
		invite(Role.OWNER, "OWNER").andExpect(status().isBadRequest());
	}

	@Test
	void removingSomeoneLogsThemOutRightAway() throws Exception {
		join(invite("STAFF"), "staff@example.com").andExpect(status().isCreated());
		MockHttpSession session = (MockHttpSession) mvc
			.perform(post("/api/auth/login").with(csrf()).param("email", "staff@example.com").param("password", PASSWORD))
			.andExpect(status().isNoContent())
			.andReturn()
			.getRequest()
			.getSession();
		mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk());
		Long staffId = accounts.findByEmail("staff@example.com").orElseThrow().getId();

		Long other = restaurants.save(new Restaurant("Other")).getId();
		mvc.perform(delete("/api/restaurants/" + other + "/people/" + staffId).with(ownerOf(other)))
			.andExpect(status().isNotFound());
		mvc.perform(delete(home + "/people/" + staffId).with(ownerOf(restaurantId)))
			.andExpect(status().isNoContent());

		mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
	}

	@Test
	void doesNotRemoveTheOwner() throws Exception {
		Account owner = accounts.save(
				new Account(restaurants.getReferenceById(restaurantId), "owner@example.com", "unused", Role.OWNER));

		mvc.perform(delete(home + "/people/" + owner.getId()).with(ownerOf(restaurantId)))
			.andExpect(status().isConflict());
		mvc.perform(get(home + "/people").with(ownerOf(restaurantId)))
			.andExpect(jsonPath("$[0].email").value("owner@example.com"))
			.andExpect(jsonPath("$[0].length()").value(3));
	}

	private String invite(String role) throws Exception {
		String json = invite(Role.OWNER, role).andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getContentAsString();
		return JsonPath.read(json, "$.token");
	}

	private ResultActions invite(Role asRole, String role) throws Exception {
		return mvc.perform(post(home + "/invites").with(signedInAs(asRole, restaurantId))
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"role\": \"" + role + "\"}"));
	}

	private ResultActions look(String token) throws Exception {
		return send("/api/auth/invite", "{\"token\": \"" + token + "\"}");
	}

	private ResultActions join(String token, String email) throws Exception {
		return send("/api/auth/join", """
				{"token": "%s", "email": "%s", "password": "%s"}
				""".formatted(token, email, PASSWORD));
	}

	private ResultActions send(String url, String json) throws Exception {
		return mvc.perform(post(url).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json));
	}

}
