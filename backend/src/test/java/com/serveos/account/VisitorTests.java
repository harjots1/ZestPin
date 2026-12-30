package com.serveos.account;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;

import com.serveos.TestDatabase;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

// Uses a real web server without MockMvc, whose csrf() helper saves sessions that ZestPin itself wouldn't.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestDatabase.class)
class VisitorTests {

	@LocalServerPort
	int port;

	@Autowired
	JdbcClient jdbc;

	// Otherwise anyone could fill the database just by opening the website again and again.
	@Test
	void visitorsWhoAreNotLoggedInAreNotSaved() throws Exception {
		HttpRequest visit = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/auth/me")).build();

		HttpResponse<Void> answer = HttpClient.newHttpClient().send(visit, BodyHandlers.discarding());

		assertThat(answer.statusCode()).isEqualTo(401);
		assertThat(jdbc.sql("SELECT count(*) FROM spring_session").query(Integer.class).single()).isZero();
	}

}
