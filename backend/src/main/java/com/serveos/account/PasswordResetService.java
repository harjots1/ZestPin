package com.serveos.account;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// Lets people who forgot their password choose a new one with a link sent to their email.
@Service
public class PasswordResetService {

	static final Duration LINK_LIFETIME = Duration.ofMinutes(30);

	// Stops someone from filling another person's inbox.
	static final int MAX_OPEN_LINKS = 3;

	private final JdbcClient jdbc;

	private final AccountRepository accounts;

	private final PasswordEncoder passwordEncoder;

	private final LoginLimit loginLimit;

	public PasswordResetService(JdbcClient jdbc, AccountRepository accounts, PasswordEncoder passwordEncoder,
			LoginLimit loginLimit) {
		this.jdbc = jdbc;
		this.accounts = accounts;
		this.passwordEncoder = passwordEncoder;
		this.loginLimit = loginLimit;
	}

	public record NewLink(String email, String token) {
	}

	// Empty when no email should be sent.
	@Transactional
	public Optional<NewLink> createLink(String typedEmail) {
		Optional<Account> account = accounts.findWithLockByEmail(AccountService.cleanEmail(typedEmail));
		if (account.isEmpty()) {
			return Optional.empty();
		}
		Long accountId = account.get().getId();
		Instant now = Instant.now();

		jdbc.sql("DELETE FROM password_resets WHERE expires_at < :now").param("now", Timestamp.from(now)).update();
		int open = jdbc.sql("SELECT count(*) FROM password_resets WHERE account_id = :accountId")
			.param("accountId", accountId)
			.query(Integer.class)
			.single();
		if (open >= MAX_OPEN_LINKS) {
			return Optional.empty();
		}

		String token = SecretToken.create();
		jdbc.sql("""
				INSERT INTO password_resets (account_id, token_hash, expires_at)
				VALUES (:accountId, :tokenHash, :expiresAt)
				""")
			.param("accountId", accountId)
			.param("tokenHash", SecretToken.hash(token))
			.param("expiresAt", Timestamp.from(now.plus(LINK_LIFETIME)))
			.update();
		return Optional.of(new NewLink(account.get().getEmail(), token));
	}

	// Returns the account's email, so its open sessions can be ended too.
	@Transactional
	public String reset(String token, String newPassword) {
		AccountService.checkPassword(newPassword);

		// Finding and deleting the link in one step means it can't be used twice, even at the same moment.
		Long accountId = jdbc.sql("""
				DELETE FROM password_resets WHERE token_hash = :tokenHash AND expires_at > :now
				RETURNING account_id
				""")
			.param("tokenHash", SecretToken.hash(token))
			.param("now", Timestamp.from(Instant.now()))
			.query(Long.class)
			.optional()
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.GONE, "This link was used or has expired"));

		Account account = accounts.findById(accountId).orElseThrow();
		account.changePasswordHash(passwordEncoder.encode(newPassword));
		// Older links must stop working too.
		jdbc.sql("DELETE FROM password_resets WHERE account_id = :accountId").param("accountId", accountId).update();
		loginLimit.clear(account.getEmail());
		return account.getEmail();
	}

}
