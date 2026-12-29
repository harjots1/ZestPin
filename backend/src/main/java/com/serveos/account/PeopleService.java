package com.serveos.account;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;

import com.serveos.restaurant.Restaurant;
import com.serveos.restaurant.RestaurantRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// Who works at a restaurant, and how new people join it.
@Service
public class PeopleService {

	static final Duration INVITE_LIFETIME = Duration.ofDays(3);

	private final SecureRandom random = new SecureRandom();

	private final AccountRepository accounts;

	private final InviteRepository invites;

	private final RestaurantRepository restaurants;

	private final AccountService accountService;

	public PeopleService(AccountRepository accounts, InviteRepository invites, RestaurantRepository restaurants,
			AccountService accountService) {
		this.accounts = accounts;
		this.invites = invites;
		this.restaurants = restaurants;
		this.accountService = accountService;
	}

	public record Person(Long id, String email, Role role) {
	}

	public record OpenInvite(Long id, Role role, Instant expiresAt) {
	}

	// The token is the secret part of the link. It is shown once and can't be looked up again.
	public record NewInvite(Long id, Role role, Instant expiresAt, String token) {
	}

	public record InviteDetails(String restaurantName, Role role) {
	}

	@Transactional(readOnly = true)
	public List<Person> listPeople(Long restaurantId) {
		return accounts.findByRestaurantId(restaurantId)
			.stream()
			.sorted(Comparator.comparing(Account::getRole).thenComparing(Account::getEmail))
			.map((account) -> new Person(account.getId(), account.getEmail(), account.getRole()))
			.toList();
	}

	// Returns the removed person's email, so their open sessions can be ended too.
	@Transactional
	public String removePerson(Long restaurantId, Long accountId) {
		Account account = accounts.findByIdAndRestaurantId(accountId, restaurantId)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Person not found"));
		if (account.getRole() == Role.OWNER) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "The owner can't be removed");
		}
		accounts.delete(account);
		return account.getEmail();
	}

	@Transactional(readOnly = true)
	public List<OpenInvite> listInvites(Long restaurantId) {
		return invites.findByRestaurantIdAndExpiresAtAfterOrderByIdDesc(restaurantId, Instant.now())
			.stream()
			.map((invite) -> new OpenInvite(invite.getId(), invite.getRole(), invite.getExpiresAt()))
			.toList();
	}

	@Transactional
	public NewInvite invite(Long restaurantId, Role role) {
		if (role == Role.OWNER) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invite a manager or staff member");
		}
		Restaurant restaurant = restaurants.findById(restaurantId)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant not found"));
		Instant now = Instant.now();
		invites.deleteByExpiresAtBefore(now);

		byte[] secret = new byte[32];
		random.nextBytes(secret);
		String token = Base64.getUrlEncoder().withoutPadding().encodeToString(secret);
		Invite saved = invites.save(new Invite(restaurant, role, hash(token), now.plus(INVITE_LIFETIME)));
		return new NewInvite(saved.getId(), role, saved.getExpiresAt(), token);
	}

	@Transactional
	public void cancelInvite(Long restaurantId, Long inviteId) {
		invites.delete(invites.findByIdAndRestaurantId(inviteId, restaurantId)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invite not found")));
	}

	@Transactional(readOnly = true)
	public InviteDetails look(String token) {
		Invite invite = invites.findByTokenHashAndExpiresAtAfter(hash(token), Instant.now())
			.orElseThrow(PeopleService::badInvite);
		return new InviteDetails(invite.getRestaurant().getName(), invite.getRole());
	}

	// Creating the account and using up the invite happen together, or not at all.
	@Transactional
	public void join(String token, String email, String password) {
		Invite invite = invites.findWithLockByTokenHashAndExpiresAtAfter(hash(token), Instant.now())
			.orElseThrow(PeopleService::badInvite);
		accountService.create(invite.getRestaurant(), email, password, invite.getRole());
		invites.delete(invite);
	}

	private static ResponseStatusException badInvite() {
		return new ResponseStatusException(HttpStatus.GONE, "This invite was used, canceled or has expired");
	}

	// A fast hash is fine here, unlike for passwords, because nobody can guess 32 random bytes.
	private static String hash(String token) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		}
		catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException(ex);
		}
	}

}
