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

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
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

	@Autowired
	JdbcClient jdbc;

	@Test
	void signsUpLogsInAndLogsOut() throws Exception {
		signUp("Owner@Example.com", PASSWORD).andExpect(status().isCreated());

		Cookie session = logIn("owner@example.com", PASSWORD)
			.andExpect(status().isNoContent())
			.andReturn()
			.getResponse()
			.getCookie("SESSION");
		mvc.perform(get("/api/auth/me").cookie(session))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.email").value("owner@example.com"))
			.andExpect(jsonPath("$.restaurantName").value("Test Restaurant"))
			.andExpect(jsonPath("$.role").value("OWNER"))
			.andExpect(jsonPath("$.length()").value(4));

		mvc.perform(post("/api/auth/logout").cookie(session).with(csrf())).andExpect(status().isNoContent());
		mvc.perform(get("/api/auth/me").cookie(session)).andExpect(status().isUnauthorized());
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
		SignedInUser owner = new SignedInUser("owner@example.com", "unused", Long.valueOf(5000), "Test Restaurant",
				Role.OWNER);

		assertThat(SecurityConfig.ownsRestaurant(owner, Long.valueOf(5000))).isTrue();
		assertThat(SecurityConfig.ownsRestaurant(owner, Long.valueOf(5001))).isFalse();
	}

	@Test
	void refusesChangesWithoutACsrfToken() throws Exception {
		mvc.perform(post("/api/auth/login").param("email", "owner@example.com").param("password", PASSWORD))
			.andExpect(status().isForbidden());
	}

	@Test
	void refusesTheSixthTryUntilTheWaitIsOver() throws Exception {
		signUp("owner@example.com", PASSWORD).andExpect(status().isCreated());
		for (int attempt = 1; attempt <= 5; attempt++) {
			logIn("owner@example.com", "wrong password").andExpect(status().isUnauthorized());
		}

		// Even the right password is refused, and changing how the email is written does not help.
		logIn("owner@example.com", PASSWORD).andExpect(status().isTooManyRequests());
		logIn(" OWNER@example.com\u0001", PASSWORD).andExpect(status().isTooManyRequests());

		jdbc.sql("UPDATE login_attempts SET started_at = now() - interval '16 minutes'").update();
		logIn("owner@example.com", PASSWORD).andExpect(status().isNoContent());
	}

	@Test
	void limitsEmailsWithoutAnAccountToo() throws Exception {
		for (int attempt = 1; attempt <= 5; attempt++) {
			logIn("nobody@example.com", PASSWORD).andExpect(status().isUnauthorized());
		}
		logIn("nobody@example.com", PASSWORD).andExpect(status().isTooManyRequests());
	}

	@Test
	void startsCountingAgainAfterASuccessfulLogin() throws Exception {
		signUp("owner@example.com", PASSWORD).andExpect(status().isCreated());
		for (int round = 1; round <= 2; round++) {
			for (int attempt = 1; attempt <= 4; attempt++) {
				logIn("owner@example.com", "wrong password").andExpect(status().isUnauthorized());
			}
			logIn("owner@example.com", PASSWORD).andExpect(status().isNoContent());
		}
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
