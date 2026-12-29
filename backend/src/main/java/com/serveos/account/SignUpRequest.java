package com.serveos.account;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// The password's length is checked in AccountService. Spring logs values that break
// the rules here, and a password must never appear in a log.
public record SignUpRequest(
		@NotBlank @Size(max = 120) String restaurantName,
		@NotBlank @Email @Size(max = 254) String email,
		@NotNull String password) {
}
