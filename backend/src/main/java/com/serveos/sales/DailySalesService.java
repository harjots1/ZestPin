package com.serveos.sales;

import java.time.LocalDate;
import java.util.List;

import com.serveos.account.Permission;
import com.serveos.account.Role;
import com.serveos.account.SignedInUser;
import com.serveos.history.History;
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

	private final History history;

	public DailySalesService(DailySalesRepository dailySales, RestaurantRepository restaurants, History history) {
		this.dailySales = dailySales;
		this.restaurants = restaurants;
		this.history = history;
	}

	@Transactional
	public DailySalesResponse add(Long restaurantId, SignedInUser user, DailySalesRequest request) {
		if (!canAddFor(user.getRole(), request.date(), LocalDate.now())) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only add sales for today or yesterday");
		}
		Restaurant restaurant = findRestaurant(restaurantId);

		// Counting the same day twice would make profit look too high.
		if (dailySales.existsByRestaurantIdAndSaleDate(restaurantId, request.date())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Sales for this day were already added");
		}

		DailySales sales = new DailySales(restaurant, request.date(), request.cashSales(), request.cardSales(),
				request.deliverySales());

		DailySalesResponse saved = DailySalesResponse.from(dailySales.save(sales));
		history.record(restaurantId, user, History.Subject.SALES, null, saved);
		return saved;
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
	public DailySalesResponse update(Long restaurantId, SignedInUser user, Long salesId, DailySalesRequest request) {
		DailySales sales = findSales(restaurantId, salesId);
		boolean movesToAnotherDay = !sales.getSaleDate().equals(request.date());
		if (movesToAnotherDay && dailySales.existsByRestaurantIdAndSaleDate(restaurantId, request.date())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Sales for this day were already added");
		}

		DailySalesResponse before = DailySalesResponse.from(sales);
		// No save() needed: Hibernate notices the change and updates the row when the method ends.
		sales.change(request.date(), request.cashSales(), request.cardSales(), request.deliverySales());
		DailySalesResponse after = DailySalesResponse.from(sales);
		if (!after.equals(before)) {
			history.record(restaurantId, user, History.Subject.SALES, before, after);
		}
		return after;
	}

	@Transactional
	public void delete(Long restaurantId, SignedInUser user, Long salesId) {
		DailySales sales = findSales(restaurantId, salesId);
		dailySales.delete(sales);
		history.record(restaurantId, user, History.Subject.SALES, DailySalesResponse.from(sales), null);
	}

	// Owners and managers may add any day. Staff may add today, or yesterday when closing runs past midnight.
	static boolean canAddFor(Role role, LocalDate date, LocalDate today) {
		return role.can(Permission.MANAGE_SALES) || date.equals(today) || date.equals(today.minusDays(1));
	}

	// Look for both IDs, so one restaurant can't touch another's sales by guessing a number.
	private DailySales findSales(Long restaurantId, Long salesId) {
		return dailySales.findByIdAndRestaurantId(salesId, restaurantId)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sales not found"));
	}

	private Restaurant findRestaurant(Long restaurantId) {
		return restaurants.findById(restaurantId)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant not found"));
	}
}
