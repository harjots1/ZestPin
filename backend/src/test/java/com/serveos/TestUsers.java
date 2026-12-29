package com.serveos;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import com.serveos.account.SignedInUser;

import org.springframework.test.web.servlet.request.RequestPostProcessor;

// Lets a test act as the signed-in owner of a restaurant.
public class TestUsers {

	public static RequestPostProcessor ownerOf(Long restaurantId) {
		SignedInUser owner = new SignedInUser("owner@example.com", "unused", restaurantId, "Test Restaurant");
		return (request) -> csrf().postProcessRequest(user(owner).postProcessRequest(request));
	}

}
