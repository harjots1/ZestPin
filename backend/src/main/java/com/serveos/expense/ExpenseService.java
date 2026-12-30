package com.serveos.expense;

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

// The rules for working with expenses live here.
@Service
public class ExpenseService {

	private final ExpenseRepository expenses;

	private final RestaurantRepository restaurants;

	private final History history;

	// Spring creates these objects and passes them in (dependency injection).
	public ExpenseService(ExpenseRepository expenses, RestaurantRepository restaurants, History history) {
		this.expenses = expenses;
		this.restaurants = restaurants;
		this.history = history;
	}

	@Transactional
	public ExpenseResponse add(Long restaurantId, SignedInUser user, ExpenseRequest request) {
		if (!canSee(user.getRole(), request.category())) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the owner can add staff pay");
		}
		Restaurant restaurant = findRestaurant(restaurantId);
		Expense expense = new Expense(restaurant, request.date(), request.amount(), request.category(),
				request.cleanItem(), request.note(), request.shouldSpread());

		ExpenseResponse saved = ExpenseResponse.from(expenses.save(expense));
		history.record(restaurantId, user, History.Subject.EXPENSE, null, saved);
		return saved;
	}

	@Transactional(readOnly = true)
	public List<ExpenseResponse> list(Long restaurantId, Role role) {
		findRestaurant(restaurantId);

		return expenses.findByRestaurantIdOrderByExpenseDateDescIdDesc(restaurantId)
			.stream()
			.filter((expense) -> canSee(role, expense.getCategory()))
			.map(ExpenseResponse::from)
			.toList();
	}

	@Transactional
	public void delete(Long restaurantId, SignedInUser user, Long expenseId) {
		// Look for both IDs, so one restaurant can't delete another's expense by guessing its number.
		Expense expense = expenses.findByIdAndRestaurantId(expenseId, restaurantId)
			.filter((found) -> canSee(user.getRole(), found.getCategory()))
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Expense not found"));

		expenses.delete(expense);
		history.record(restaurantId, user, History.Subject.EXPENSE, ExpenseResponse.from(expense), null);
	}

	// What people earn is private, so only some roles see the STAFF category.
	private static boolean canSee(Role role, ExpenseCategory category) {
		return category != ExpenseCategory.STAFF || role.can(Permission.SEE_STAFF_PAY);
	}

	private Restaurant findRestaurant(Long restaurantId) {
		return restaurants.findById(restaurantId)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant not found"));
	}

}
