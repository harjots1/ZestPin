package com.serveos.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;

import com.serveos.TestDatabase;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

// Uses a real web server, because the pretend one leaves out the cookie settings.
// Spring Session saves in its own transaction, so these tests clean up after themselves instead of rolling back.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class SavedLoginTests {

	private static final String EMAIL = "saved-login@example.com";

	private static final String PASSWORD = "made-up test password";

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcClient jdbc;

	private Cookie login;

	@BeforeEach
	void logIn() throws Exception {
		mvc.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("""
				{"restaurantName": "Saved Login Restaurant", "email": "%s", "password": "%s"}
				""".formatted(EMAIL, PASSWORD))).andExpect(status().isCreated());
		login = mvc.perform(post("/api/auth/login").with(csrf()).param("email", EMAIL).param("password", PASSWORD))
			.andExpect(status().isNoContent())
			.andReturn()
			.getResponse()
			.getCookie("SESSION");
	}

	@AfterEach
	void cleanUp() {
		jdbc.sql("DELETE FROM spring_session WHERE principal_name = :email").param("email", EMAIL).update();
		jdbc.sql("DELETE FROM accounts WHERE email = :email").param("email", EMAIL).update();
		jdbc.sql("DELETE FROM restaurants WHERE name = 'Saved Login Restaurant'").update();
	}

	@Test
	void savesTheLoginWithoutThePasswordOrItsHash() {
		byte[] saved = jdbc.sql("""
				SELECT attribute_bytes FROM spring_session_attributes JOIN spring_session ON primary_id = session_primary_id
				WHERE principal_name = :email AND attribute_name = 'SPRING_SECURITY_CONTEXT'
				""").param("email", EMAIL).query(byte[].class).single();

		String text = new String(saved, StandardCharsets.ISO_8859_1);
		assertThat(text).contains(EMAIL).doesNotContain(PASSWORD).doesNotContain("{bcrypt}");
	}

	@Test
	void protectsTheLoginCookie() {
		assertThat(login.isHttpOnly()).isTrue();
		assertThat(login.getAttribute("SameSite")).isEqualToIgnoringCase("lax");
	}

	@Test
	void asksPeopleToLogInAgainWhenASavedLoginIsUnreadable() throws Exception {
		mvc.perform(get("/api/auth/me").cookie(login)).andExpect(status().isOk());
		jdbc.sql("UPDATE spring_session_attributes SET attribute_bytes = '\\x00'").update();

		mvc.perform(get("/api/auth/me").cookie(login)).andExpect(status().isUnauthorized());
	}

}
