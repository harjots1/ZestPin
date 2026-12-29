package com.serveos.account;

import java.util.List;

import com.serveos.account.PeopleService.InviteDetails;
import com.serveos.account.PeopleService.NewInvite;
import com.serveos.account.PeopleService.OpenInvite;
import com.serveos.account.PeopleService.Person;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.User;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// The /api/restaurants addresses are for owners only. The /api/auth ones are for people opening an invite.
@RestController
public class PeopleController {

	private final PeopleService service;

	private final SessionRegistry sessions;

	public PeopleController(PeopleService service, SessionRegistry sessions) {
		this.service = service;
		this.sessions = sessions;
	}

	record InviteRequest(@NotNull Role role) {
	}

	// Secrets travel in the body, because web addresses end up in logs and browser history.
	// They have no rules that could fail with their value in the log (see SignUpRequest).
	record TokenRequest(@NotNull String token) {
	}

	record JoinRequest(@NotNull String token, @NotBlank @Email @Size(max = 254) String email,
			@NotNull String password) {
	}

	@GetMapping("/api/restaurants/{restaurantId}/people")
	public List<Person> people(@PathVariable Long restaurantId) {
		return service.listPeople(restaurantId);
	}

	@DeleteMapping("/api/restaurants/{restaurantId}/people/{accountId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void remove(@PathVariable Long restaurantId, @PathVariable Long accountId) {
		String email = service.removePerson(restaurantId, accountId);
		// End their open sessions, so losing access takes effect right away.
		sessions.getAllSessions(new User(email, "", List.of()), false).forEach(SessionInformation::expireNow);
	}

	@GetMapping("/api/restaurants/{restaurantId}/invites")
	public List<OpenInvite> invites(@PathVariable Long restaurantId) {
		return service.listInvites(restaurantId);
	}

	@PostMapping("/api/restaurants/{restaurantId}/invites")
	@ResponseStatus(HttpStatus.CREATED)
	public NewInvite invite(@PathVariable Long restaurantId, @Valid @RequestBody InviteRequest request) {
		return service.invite(restaurantId, request.role());
	}

	@DeleteMapping("/api/restaurants/{restaurantId}/invites/{inviteId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void cancel(@PathVariable Long restaurantId, @PathVariable Long inviteId) {
		service.cancelInvite(restaurantId, inviteId);
	}

	@PostMapping("/api/auth/invite")
	public InviteDetails look(@Valid @RequestBody TokenRequest request) {
		return service.look(request.token());
	}

	@PostMapping("/api/auth/join")
	@ResponseStatus(HttpStatus.CREATED)
	public void join(@Valid @RequestBody JoinRequest request) {
		service.join(request.token(), request.email(), request.password());
	}

}
