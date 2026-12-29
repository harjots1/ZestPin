package com.serveos;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import com.serveos.account.Role;
import com.serveos.account.SignedInUser;

import org.springframework.test.web.servlet.request.RequestPostProcessor;

// Lets a test act as someone who is signed in at a restaurant.
public class TestUsers {

	public static RequestPostProcessor ownerOf(Long restaurantId) {
		return signedInAs(Role.OWNER, restaurantId);
	}

	public static RequestPostProcessor signedInAs(Role role, Long restaurantId) {
		SignedInUser person = new SignedInUser("person@example.com", "unused", restaurantId, "Test Restaurant", role);
		return (request) -> csrf().postProcessRequest(user(person).postProcessRequest(request));
	}

}
