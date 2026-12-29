package com.serveos.account;

// What the website may know about the signed-in person. The password hash is left out on purpose.
public record AccountResponse(String email, Long restaurantId, String restaurantName, Role role) {

	static AccountResponse from(SignedInUser user) {
		return new AccountResponse(user.getUsername(), user.getRestaurantId(), user.getRestaurantName(),
				user.getRole());
	}

}
