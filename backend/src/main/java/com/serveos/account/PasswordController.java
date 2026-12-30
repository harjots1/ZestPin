package com.serveos.account;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.User;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class PasswordController {

	private final PasswordResetService service;

	private final AccountMail mail;

	private final SessionRegistry sessions;

	private final TaskExecutor background;

	PasswordController(PasswordResetService service, AccountMail mail, SessionRegistry sessions,
			@Qualifier("applicationTaskExecutor") TaskExecutor background) {
		this.service = service;
		this.mail = mail;
		this.sessions = sessions;
		this.background = background;
	}

	record ForgotRequest(@NotBlank @Email @Size(max = 254) String email) {
	}

	// No rules here that could fail with a secret in the log (see SignUpRequest).
	record ResetRequest(@NotNull String token, @NotNull String password) {
	}

	// Always the same answer. The work happens in the background, so the time it takes
	// doesn't reveal which emails have an account either.
	@PostMapping("/forgot")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void forgot(@Valid @RequestBody ForgotRequest request) {
		background.execute(() -> service.createLink(request.email())
			.ifPresent((link) -> mail.sendResetLink(link.email(), link.token())));
	}

	@PostMapping("/reset")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void reset(@Valid @RequestBody ResetRequest request) {
		String email = service.reset(request.token(), request.password());
		// Someone who knew the old password may still be logged in, so end every open session.
		sessions.getAllSessions(new User(email, "", List.of()), false).forEach(SessionInformation::expireNow);
		background.execute(() -> mail.sendPasswordChanged(email));
	}

}
