package com.serveos.account;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import com.serveos.restaurant.Restaurant;
import com.serveos.restaurant.RestaurantRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccountService implements UserDetailsService {

	private static final int MIN_PASSWORD_LENGTH = 12;

	// bcrypt, which hashes our passwords, can't use more than 72 bytes.
	private static final int MAX_PASSWORD_BYTES = 72;

	private final AccountRepository accounts;

	private final RestaurantRepository restaurants;

	private final PasswordEncoder passwordEncoder;

	public AccountService(AccountRepository accounts, RestaurantRepository restaurants,
			PasswordEncoder passwordEncoder) {
		this.accounts = accounts;
		this.restaurants = restaurants;
		this.passwordEncoder = passwordEncoder;
	}

	// Creates the restaurant and its first account together. If one fails, neither is saved.
	@Transactional
	public void signUp(SignUpRequest request) {
		Restaurant restaurant = restaurants.save(new Restaurant(request.restaurantName().strip()));
		create(restaurant, request.email(), request.password(), Role.OWNER);
	}

	// The one place that creates accounts, so every new password follows the same rules.
	void create(Restaurant restaurant, String typedEmail, String password, Role role) {
		checkPassword(password);

		String email = cleanEmail(typedEmail);
		if (accounts.existsByEmail(email)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "This email already has an account");
		}

		accounts.save(new Account(restaurant, email, passwordEncoder.encode(password), role));
	}

	static void checkPassword(String password) {
		if (password.length() < MIN_PASSWORD_LENGTH
				|| password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password is too short or too long");
		}
	}

	// Spring Security calls this when someone logs in, then compares the password with the hash itself.
	@Override
	@Transactional(readOnly = true)
	public UserDetails loadUserByUsername(String email) {
		Account account = accounts.findByEmail(cleanEmail(email))
			.orElseThrow(() -> new UsernameNotFoundException("Account not found"));
		Restaurant restaurant = account.getRestaurant();

		return new SignedInUser(account.getEmail(), account.getPasswordHash(), restaurant.getId(),
				restaurant.getName(), account.getRole());
	}

	// Owner@Example.com and owner@example.com are the same person. Spring Security trims the email
	// before checking it, so we must too, or hidden characters would get a fresh set of login tries.
	static String cleanEmail(String email) {
		return email.trim().strip().toLowerCase(Locale.ROOT);
	}

}
