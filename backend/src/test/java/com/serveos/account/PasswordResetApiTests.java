package com.serveos.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.serveos.TestDatabase;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.core.task.support.TaskExecutorAdapter;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabase.class)
@Transactional
class PasswordResetApiTests {

	private static final String EMAIL = "owner@example.com";

	private static final String OLD = "made-up test password";

	private static final String NEW = "another made-up password";

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcClient jdbc;

	@MockitoBean
	JavaMailSender sender;

	// Runs background work right away, so tests don't have to wait for it.
	@TestBean(name = "applicationTaskExecutor")
	AsyncTaskExecutor background;

	static AsyncTaskExecutor background() {
		return new TaskExecutorAdapter(Runnable::run);
	}

	@BeforeEach
	void signUp() throws Exception {
		send("signup", """
				{"restaurantName": "Test Restaurant", "email": "%s", "password": "%s"}
				""".formatted(EMAIL, OLD)).andExpect(status().isCreated());
	}

	@Test
	void changesThePasswordAndLogsOutEveryDevice() throws Exception {
		MockHttpSession oldSession = (MockHttpSession) logIn(OLD).andExpect(status().isNoContent())
			.andReturn()
			.getRequest()
			.getSession();
		forgot("Owner@Example.com").andExpect(status().isNoContent());
		String token = tokenFromLastEmail();

		reset(token, NEW).andExpect(status().isNoContent());

		mvc.perform(get("/api/auth/me").session(oldSession)).andExpect(status().isUnauthorized());
		logIn(OLD).andExpect(status().isUnauthorized());
		logIn(NEW).andExpect(status().isNoContent());
		assertThat(lastEmail().getSubject()).isEqualTo("Your ZestPin password was changed");
		assertThat(lastEmail().getTo()).containsExactly(EMAIL);
	}

	@Test
	void eachLinkWorksOnceAndCancelsOlderLinks() throws Exception {
		forgot(EMAIL);
		String older = tokenFromLastEmail();
		forgot(EMAIL);
		String newer = tokenFromLastEmail();

		reset(newer, NEW).andExpect(status().isNoContent());

		reset(newer, OLD).andExpect(status().isGone());
		reset(older, OLD).andExpect(status().isGone());
	}

	@Test
	void refusesExpiredAndMadeUpLinks() throws Exception {
		forgot(EMAIL);
		String token = tokenFromLastEmail();
		jdbc.sql("UPDATE password_resets SET expires_at = now() - interval '1 second'").update();

		reset(token, NEW).andExpect(status().isGone());
		reset("made-up", NEW).andExpect(status().isGone());
		logIn(OLD).andExpect(status().isNoContent());
	}

	@Test
	void givesTheSameAnswerForUnknownEmailsButSendsNothing() throws Exception {
		forgot("nobody@example.com").andExpect(status().isNoContent());

		verify(sender, never()).send(any(SimpleMailMessage.class));
	}

	@Test
	void answersNormallyWhenTheEmailCannotBeSent() throws Exception {
		doThrow(new MailSendException("made-up problem")).when(sender).send(any(SimpleMailMessage.class));

		forgot(EMAIL).andExpect(status().isNoContent());
	}

	@Test
	void stopsAfterThreeEmails() throws Exception {
		for (int i = 0; i < 5; i++) {
			forgot(EMAIL).andExpect(status().isNoContent());
		}

		verify(sender, times(PasswordResetService.MAX_OPEN_LINKS)).send(any(SimpleMailMessage.class));
	}

	@Test
	void aShortPasswordDoesNotUseUpTheLink() throws Exception {
		forgot(EMAIL);
		String token = tokenFromLastEmail();

		reset(token, "short").andExpect(status().isBadRequest());
		reset(token, NEW).andExpect(status().isNoContent());
	}

	@Test
	void letsLockedOutPeopleBackIn() throws Exception {
		for (int i = 0; i <= LoginLimit.MAX_ATTEMPTS; i++) {
			logIn("wrong password");
		}
		logIn(OLD).andExpect(status().isTooManyRequests());

		forgot(EMAIL);
		reset(tokenFromLastEmail(), NEW).andExpect(status().isNoContent());
		logIn(NEW).andExpect(status().isNoContent());
	}

	@Test
	void savesOnlyAHashOfTheLink() throws Exception {
		forgot(EMAIL);

		assertThat(jdbc.sql("SELECT token_hash FROM password_resets").query(String.class).single())
			.isEqualTo(SecretToken.hash(tokenFromLastEmail()));
	}

	private SimpleMailMessage lastEmail() {
		ArgumentCaptor<SimpleMailMessage> message = ArgumentCaptor.forClass(SimpleMailMessage.class);
		verify(sender, atLeast(1)).send(message.capture());
		return message.getValue();
	}

	private String tokenFromLastEmail() {
		String text = lastEmail().getText();
		assertThat(text).contains("http://localhost:5173/#reset=");
		return text.split("#reset=")[1].split("\\s")[0];
	}

	private ResultActions forgot(String email) throws Exception {
		return send("forgot", "{\"email\": \"%s\"}".formatted(email));
	}

	private ResultActions reset(String token, String password) throws Exception {
		return send("reset", "{\"token\": \"%s\", \"password\": \"%s\"}".formatted(token, password));
	}

	private ResultActions send(String path, String json) throws Exception {
		return mvc
			.perform(post("/api/auth/" + path).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private ResultActions logIn(String password) throws Exception {
		return mvc.perform(post("/api/auth/login").with(csrf()).param("email", EMAIL).param("password", password));
	}

}
