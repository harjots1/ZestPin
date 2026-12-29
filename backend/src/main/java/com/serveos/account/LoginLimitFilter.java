package com.serveos.account;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

// Runs just before Spring Security checks a password.
class LoginLimitFilter extends OncePerRequestFilter {

	private final LoginLimit limit;

	private final RequestMatcher loginRequest;

	LoginLimitFilter(LoginLimit limit, RequestMatcher loginRequest) {
		this.limit = limit;
		this.loginRequest = loginRequest;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		String email = request.getParameter("email");
		if (loginRequest.matches(request) && email != null && !limit.allows(AccountService.cleanEmail(email))) {
			response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
			return;
		}
		chain.doFilter(request, response);
	}

}
