package com.serveos.sales;

import java.time.LocalDate;
import java.util.List;

import com.serveos.account.Permission;
import com.serveos.account.Role;
import com.serveos.restaurant.Restaurant;
import com.serveos.restaurant.RestaurantRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DailySalesService {

	private final DailySalesRepository dailySales;

	private final RestaurantRepository restaurants;

	public DailySalesService(DailySalesRepository dailySales, RestaurantRepository restaurants) {
		this.dailySales = dailySales;
		this.restaurants = restaurants;
	}

	@Transactional
	public DailySalesResponse add(Long restaurantId, Role role, DailySalesRequest request) {
		if (!canAddFor(role, request.date(), LocalDate.now())) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only add today's sales");
		}
		Restaurant restaurant = findRestaurant(restaurantId);

		// Counting the same day twice would make profit look too high.
		if (dailySales.existsByRestaurantIdAndSaleDate(restaurantId, request.date())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Sales for this day were already added");
		}

		DailySales sales = new DailySales(restaurant, request.date(), request.cashSales(), request.cardSales(),
				request.deliverySales());

		return DailySalesResponse.from(dailySales.save(sales));
	}

	@Transactional(readOnly = true)
	public List<DailySalesResponse> list(Long restaurantId) {
		findRestaurant(restaurantId);

		return dailySales.findByRestaurantIdOrderBySaleDateDesc(restaurantId)
			.stream()
			.map(DailySalesResponse::from)
			.toList();
	}

	@Transactional
	public void delete(Long restaurantId, Long salesId) {
		// Look for both IDs, so one restaurant can't delete another's sales by guessing a number.
		DailySales sales = dailySales.findByIdAndRestaurantId(salesId, restaurantId)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sales not found"));

		dailySales.delete(sales);
	}

	// Owners and managers may add any day. Staff may add only today.
	static boolean canAddFor(Role role, LocalDate date, LocalDate today) {
		return role.can(Permission.MANAGE_SALES) || date.equals(today);
	}

	private Restaurant findRestaurant(Long restaurantId) {
		return restaurants.findById(restaurantId)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant not found"));
	}
}
