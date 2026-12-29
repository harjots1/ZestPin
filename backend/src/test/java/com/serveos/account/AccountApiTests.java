package com.serveos.account;

import static com.serveos.TestUsers.ownerOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.serveos.TestDatabase;
import com.serveos.restaurant.Restaurant;
import com.serveos.restaurant.RestaurantRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabase.class)
@Transactional
class AccountApiTests {

	private static final String PASSWORD = "made-up test password";

	@Autowired
	MockMvc mvc;

	@Autowired
	AccountRepository accounts;

	@Autowired
	RestaurantRepository restaurants;

	@Test
	void signsUpLogsInAndLogsOut() throws Exception {
		signUp("Owner@Example.com", PASSWORD).andExpect(status().isCreated());

		MockHttpSession session = (MockHttpSession) logIn("owner@example.com", PASSWORD)
			.andExpect(status().isNoContent())
			.andReturn()
			.getRequest()
			.getSession();
		mvc.perform(get("/api/auth/me").session(session))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.email").value("owner@example.com"))
			.andExpect(jsonPath("$.restaurantName").value("Test Restaurant"))
			.andExpect(jsonPath("$.length()").value(3));

		mvc.perform(post("/api/auth/logout").session(session).with(csrf())).andExpect(status().isNoContent());
		assertThat(session.isInvalid()).isTrue();
	}

	@Test
	void savesOnlyAHashOfThePassword() throws Exception {
		signUp("owner@example.com", PASSWORD).andExpect(status().isCreated());

		String saved = accounts.findByEmail("owner@example.com").orElseThrow().getPasswordHash();
		assertThat(saved).startsWith("{bcrypt}").doesNotContain(PASSWORD);
	}

	@Test
	void givesTheSameAnswerForAWrongPasswordAndAnUnknownEmail() throws Exception {
		signUp("owner@example.com", PASSWORD).andExpect(status().isCreated());

		logIn("owner@example.com", "wrong password").andExpect(status().isUnauthorized())
			.andExpect(content().string(""));
		logIn("nobody@example.com", PASSWORD).andExpect(status().isUnauthorized()).andExpect(content().string(""));
	}

	@Test
	void rejectsAnEmailThatIsAlreadyUsed() throws Exception {
		signUp("owner@example.com", PASSWORD).andExpect(status().isCreated());
		signUp("OWNER@example.com", PASSWORD).andExpect(status().isConflict());
	}

	@Test
	void rejectsBadSignUps() throws Exception {
		signUp("owner@example.com", "too short").andExpect(status().isBadRequest());
		signUp("owner@example.com", "x".repeat(73)).andExpect(status().isBadRequest());
		signUp("not an email", PASSWORD).andExpect(status().isBadRequest());
	}

	@Test
	void asksPeopleToLogInFirst() throws Exception {
		mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/restaurants/1/expenses")).andExpect(status().isUnauthorized());
	}

	@Test
	void letsOwnersOpenOnlyTheirOwnRestaurant() throws Exception {
		Long mine = restaurants.save(new Restaurant("Mine")).getId();
		Long theirs = restaurants.save(new Restaurant("Theirs")).getId();

		for (String page : new String[] { "expenses", "daily-sales", "profit/months?date=2026-12-22" }) {
			mvc.perform(get("/api/restaurants/" + mine + "/" + page).with(ownerOf(mine))).andExpect(status().isOk());
			mvc.perform(get("/api/restaurants/" + theirs + "/" + page).with(ownerOf(mine)))
				.andExpect(status().isForbidden());
		}
	}

	// Java reuses small Long objects, so comparing them with == only works up to 127.
	@Test
	void comparesBigRestaurantNumbersCorrectly() {
		SignedInUser owner = new SignedInUser("owner@example.com", "unused", Long.valueOf(5000), "Test Restaurant");

		assertThat(SecurityConfig.ownsRestaurant(owner, Long.valueOf(5000))).isTrue();
		assertThat(SecurityConfig.ownsRestaurant(owner, Long.valueOf(5001))).isFalse();
	}

	@Test
	void refusesChangesWithoutACsrfToken() throws Exception {
		mvc.perform(post("/api/auth/login").param("email", "owner@example.com").param("password", PASSWORD))
			.andExpect(status().isForbidden());
	}

	private ResultActions signUp(String email, String password) throws Exception {
		String json = """
				{"restaurantName": "Test Restaurant", "email": "%s", "password": "%s"}
				""".formatted(email, password);

		return mvc
			.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private ResultActions logIn(String email, String password) throws Exception {
		return mvc
			.perform(post("/api/auth/login").with(csrf()).param("email", email).param("password", password));
	}

}
