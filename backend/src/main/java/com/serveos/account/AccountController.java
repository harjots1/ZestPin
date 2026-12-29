package com.serveos.account;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// Logging in and out isn't here, because Spring Security handles both (see SecurityConfig).
@RestController
@RequestMapping("/api/auth")
public class AccountController {

	private final AccountService service;

	public AccountController(AccountService service) {
		this.service = service;
	}

	@PostMapping("/signup")
	@ResponseStatus(HttpStatus.CREATED)
	public void signUp(@Valid @RequestBody SignUpRequest request) {
		service.signUp(request);
	}

	@GetMapping("/me")
	public AccountResponse me(@AuthenticationPrincipal SignedInUser user) {
		return AccountResponse.from(user);
	}

}
