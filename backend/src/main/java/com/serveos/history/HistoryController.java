package com.serveos.history;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Read-only on purpose. SecurityConfig lets only owners in, because history includes staff pay.
@RestController
public class HistoryController {

	private final History history;

	public HistoryController(History history) {
		this.history = history;
	}

	@GetMapping("/api/restaurants/{restaurantId}/history")
	public List<History.Entry> list(@PathVariable Long restaurantId,
			@RequestParam(defaultValue = "" + Long.MAX_VALUE) long before) {
		return history.list(restaurantId, before);
	}

}
