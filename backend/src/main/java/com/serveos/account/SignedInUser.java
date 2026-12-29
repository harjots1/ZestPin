package com.serveos.account;

import java.util.List;

import org.springframework.security.core.userdetails.User;

// Who is signed in. Spring Security remembers this for each session.
public class SignedInUser extends User {

	private final Long restaurantId;

	private final String restaurantName;

	private final Role role;

	public SignedInUser(String email, String passwordHash, Long restaurantId, String restaurantName,
			Role role) {
		super(email, passwordHash, List.of());
		this.restaurantId = restaurantId;
		this.restaurantName = restaurantName;
		this.role = role;
	}

	public Long getRestaurantId() {
		return restaurantId;
	}

	public String getRestaurantName() {
		return restaurantName;
	}

	public Role getRole() {
		return role;
	}

}
