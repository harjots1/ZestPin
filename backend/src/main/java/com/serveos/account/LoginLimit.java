package com.serveos.account;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Slows down password guessing by allowing only a few login tries for each email.
@Component
public class LoginLimit {

	static final int MAX_ATTEMPTS = 5;

	static final int WAIT_MINUTES = 15;

	// Matches the email column. A longer email can't have an account, so there is nothing to protect.
	private static final int MAX_EMAIL_LENGTH = 254;

	private final JdbcClient jdbc;

	public LoginLimit(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	// Counts this try before the password is checked, so many tries at the same moment can't slip through.
	boolean allows(String email) {
		if (email.length() > MAX_EMAIL_LENGTH) {
			return true;
		}

		// Forget everyone whose wait is over.
		jdbc.sql("DELETE FROM login_attempts WHERE started_at < now() - make_interval(mins => :minutes)")
			.param("minutes", WAIT_MINUTES)
			.update();

		// Add a row for the first try, or add 1 to the row that is already there.
		int attempts = jdbc.sql("""
				INSERT INTO login_attempts (email, attempts) VALUES (:email, 1)
				ON CONFLICT (email) DO UPDATE SET attempts = login_attempts.attempts + 1
				RETURNING attempts
				""").param("email", email).query(Integer.class).single();

		return !isTooMany(attempts);
	}

	// Logging in successfully starts the count again.
	void clear(String email) {
		jdbc.sql("DELETE FROM login_attempts WHERE email = :email").param("email", email).update();
	}

	// Try number 5 is still allowed. Try number 6 is not.
	static boolean isTooMany(int attempts) {
		return attempts > MAX_ATTEMPTS;
	}

}
