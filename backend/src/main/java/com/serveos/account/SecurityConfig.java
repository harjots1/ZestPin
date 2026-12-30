package com.serveos.account;

import jakarta.servlet.DispatcherType;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.security.web.util.matcher.RequestMatcher;

// The guard at the front door. Every request passes through here before it reaches a controller.
@Configuration
public class SecurityConfig {

	private static final String RESTAURANT = "/api/restaurants/{restaurantId:\\d{1,18}}";

	@Bean
	SecurityFilterChain security(HttpSecurity http, LoginLimit limit, SessionRegistry sessions) throws Exception {
		RequestMatcher loginRequest = PathPatternRequestMatcher.withDefaults()
			.matcher(HttpMethod.POST, "/api/auth/login");

		return http
			.addFilterBefore(new LoginLimitFilter(limit, loginRequest), UsernamePasswordAuthenticationFilter.class)
			// Rules are read from top to bottom. Anything we didn't list is refused.
			.authorizeHttpRequests((rules) -> rules
				.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
				.requestMatchers(HttpMethod.POST, "/api/auth/signup", "/api/auth/invite", "/api/auth/join",
						"/api/auth/forgot", "/api/auth/reset")
				.permitAll()
				.requestMatchers("/api/auth/me").authenticated()
				.requestMatchers(HttpMethod.POST, RESTAURANT + "/daily-sales").access(allows(Permission.ADD_RECENT_SALES))
				.requestMatchers(RESTAURANT + "/daily-sales/**").access(allows(Permission.MANAGE_SALES))
				.requestMatchers(RESTAURANT + "/expenses/**").access(allows(Permission.MANAGE_EXPENSES))
				.requestMatchers(RESTAURANT + "/profit/**").access(allows(Permission.SEE_PROFIT))
				.requestMatchers(RESTAURANT + "/people/**", RESTAURANT + "/invites/**")
				.access(allows(Permission.MANAGE_PEOPLE))
				.requestMatchers(RESTAURANT + "/history").access(allows(Permission.SEE_HISTORY))
				.anyRequest().denyAll())
			.formLogin((login) -> login.loginProcessingUrl("/api/auth/login")
				.usernameParameter("email")
				.successHandler((request, response, user) -> {
					limit.clear(user.getName());
					response.setStatus(HttpStatus.NO_CONTENT.value());
				})
				.failureHandler((request, response, problem) -> response.setStatus(HttpStatus.UNAUTHORIZED.value())))
			.logout((logout) -> logout.logoutUrl("/api/auth/logout")
				.logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
			// Remember every open session (-1 means no limit), so removing a person can end theirs.
			.sessionManagement((management) -> management.maximumSessions(-1)
				.sessionRegistry(sessions)
				.expiredSessionStrategy(
						(event) -> event.getResponse().setStatus(HttpStatus.UNAUTHORIZED.value())))
			// Answer 401 when nobody is signed in. The website then shows the login screen.
			.exceptionHandling((errors) -> errors
				.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
			// Stops other websites from sending changes in a signed-in person's name (CSRF).
			.csrf((csrf) -> csrf.spa())
			.build();
	}

	// Lives in memory, like the sessions themselves. Running several servers would need a shared store.
	@Bean
	SessionRegistry sessionRegistry() {
		return new SessionRegistryImpl();
	}

	// Tells the registry when a session ends.
	@Bean
	HttpSessionEventPublisher sessionEvents() {
		return new HttpSessionEventPublisher();
	}

	// Hashes passwords with bcrypt. It is slow on purpose, which makes guessing expensive.
	@Bean
	PasswordEncoder passwordEncoder() {
		return PasswordEncoderFactories.createDelegatingPasswordEncoder();
	}

	// Two questions for every request: is this your restaurant, and does your role allow it?
	private static AuthorizationManager<RequestAuthorizationContext> allows(Permission permission) {
		return (authentication, request) -> {
			Authentication current = authentication.get();
			Long requestedId = Long.valueOf(request.getVariables().get("restaurantId"));
			return new AuthorizationDecision(current != null && current.getPrincipal() instanceof SignedInUser user
					&& ownsRestaurant(user, requestedId) && user.getRole().can(permission));
		};
	}

	// true lets the person in. false keeps them out.
	static boolean ownsRestaurant(SignedInUser user, Long requestedId) {
		return user.getRestaurantId().equals(requestedId);
	}

}
