package com.serveos.sales;

import java.util.List;

import com.serveos.account.SignedInUser;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// SecurityConfig decides who may use each of these before any of them runs.
@RestController
@RequestMapping("/api/restaurants/{restaurantId}/daily-sales")
public class DailySalesController {

	private final DailySalesService service;

	public DailySalesController(DailySalesService service) {
		this.service = service;
	}

	@GetMapping
	public List<DailySalesResponse> list(@PathVariable Long restaurantId) {
		return service.list(restaurantId);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public DailySalesResponse add(@PathVariable Long restaurantId, @AuthenticationPrincipal SignedInUser user,
			@Valid @RequestBody DailySalesRequest request) {
		return service.add(restaurantId, user, request);
	}

	@PutMapping("/{salesId}")
	public DailySalesResponse update(@PathVariable Long restaurantId, @AuthenticationPrincipal SignedInUser user,
			@PathVariable Long salesId, @Valid @RequestBody DailySalesRequest request) {
		return service.update(restaurantId, user, salesId, request);
	}

	@DeleteMapping("/{salesId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable Long restaurantId, @AuthenticationPrincipal SignedInUser user,
			@PathVariable Long salesId) {
		service.delete(restaurantId, user, salesId);
	}

}
