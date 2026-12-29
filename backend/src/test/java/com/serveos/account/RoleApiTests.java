package com.serveos.account;

import static com.serveos.TestUsers.signedInAs;
import static com.serveos.account.Role.MANAGER;
import static com.serveos.account.Role.OWNER;
import static com.serveos.account.Role.STAFF;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.serveos.TestDatabase;
import com.serveos.expense.Expense;
import com.serveos.expense.ExpenseCategory;
import com.serveos.expense.ExpenseRepository;
import com.serveos.restaurant.Restaurant;
import com.serveos.restaurant.RestaurantRepository;
import com.serveos.sales.DailySales;
import com.serveos.sales.DailySalesRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

// What each role can and can't do, checked on the backend.
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabase.class)
@Transactional
class RoleApiTests {

	private static final int ALLOWED = 200;

	private static final int CREATED = 201;

	private static final int REFUSED = 403;

	@Autowired
	MockMvc mvc;

	@Autowired
	RestaurantRepository restaurants;

	@Autowired
	DailySalesRepository dailySales;

	@Autowired
	ExpenseRepository expenses;

	private Restaurant restaurant;

	private String home;

	@BeforeEach
	void addRestaurant() {
		restaurant = restaurants.save(new Restaurant("Test Restaurant"));
		home = "/api/restaurants/" + restaurant.getId();
	}

	@Test
	void onlyTheOwnerSeesProfit() throws Exception {
		for (String page : new String[] { "/profit?period=MONTH&date=2026-12-22", "/profit/months?date=2026-12-22" }) {
			open(OWNER, page, ALLOWED);
			open(MANAGER, page, REFUSED);
			open(STAFF, page, REFUSED);
		}
	}

	@Test
	void staffCannotSeeSalesOrExpenses() throws Exception {
		for (String page : new String[] { "/daily-sales", "/expenses" }) {
			open(OWNER, page, ALLOWED);
			open(MANAGER, page, ALLOWED);
			open(STAFF, page, REFUSED);
		}
	}

	@Test
	void staffAddOnlyTodayOrYesterday() throws Exception {
		LocalDate today = LocalDate.now();

		addSales(STAFF, today.minusDays(2), REFUSED);
		addSales(STAFF, today.plusDays(1), REFUSED);
		addSales(STAFF, today, CREATED);
		addSales(STAFF, today.minusDays(1), CREATED);
		addSales(MANAGER, today.minusDays(2), CREATED);
		addSales(OWNER, today.minusDays(3), CREATED);
	}

	@Test
	void staffCannotChangeSalesOrTouchExpenses() throws Exception {
		Long salesId = dailySales.save(new DailySales(restaurant, LocalDate.now(), BigDecimal.TEN, BigDecimal.ZERO,
				BigDecimal.ZERO)).getId();
		Long expenseId = addExpenseRow(ExpenseCategory.FOOD);

		changeSales(STAFF, salesId, REFUSED);
		remove(STAFF, "/daily-sales/" + salesId, REFUSED);
		remove(STAFF, "/expenses/" + expenseId, REFUSED);
		addExpense(STAFF, "FOOD", REFUSED);

		changeSales(MANAGER, salesId, ALLOWED);
		remove(MANAGER, "/daily-sales/" + salesId, 204);
		remove(MANAGER, "/expenses/" + expenseId, 204);
		addExpense(MANAGER, "FOOD", CREATED);
	}

	@Test
	void onlyTheOwnerSeesAndChangesStaffPay() throws Exception {
		Long payId = addExpenseRow(ExpenseCategory.STAFF);

		mvc.perform(get(home + "/expenses").with(signedInAs(MANAGER, restaurant.getId())))
			.andExpect(jsonPath("$.length()").value(0));
		mvc.perform(get(home + "/expenses").with(signedInAs(OWNER, restaurant.getId())))
			.andExpect(jsonPath("$.length()").value(1));
		addExpense(MANAGER, "STAFF", REFUSED);
		remove(MANAGER, "/expenses/" + payId, 404);
		addExpense(OWNER, "STAFF", CREATED);
		remove(OWNER, "/expenses/" + payId, 204);
	}

	private Long addExpenseRow(ExpenseCategory category) {
		return expenses
			.save(new Expense(restaurant, LocalDate.now(), BigDecimal.TEN, category, null, null, false))
			.getId();
	}

	private void open(Role role, String page, int expected) throws Exception {
		mvc.perform(get(home + page).with(signedInAs(role, restaurant.getId())))
			.andExpect(status().is(expected));
	}

	private void remove(Role role, String path, int expected) throws Exception {
		mvc.perform(delete(home + path).with(signedInAs(role, restaurant.getId())))
			.andExpect(status().is(expected));
	}

	private void addSales(Role role, LocalDate date, int expected) throws Exception {
		send(role, "/daily-sales", """
				{"date": "%s", "cashSales": 1, "cardSales": 0, "deliverySales": 0}
				""".formatted(date), expected);
	}

	private void changeSales(Role role, Long salesId, int expected) throws Exception {
		String json = """
				{"date": "%s", "cashSales": 2, "cardSales": 0, "deliverySales": 0}
				""".formatted(LocalDate.now());
		mvc.perform(put(home + "/daily-sales/" + salesId).with(signedInAs(role, restaurant.getId()))
			.contentType(MediaType.APPLICATION_JSON)
			.content(json)).andExpect(status().is(expected));
	}

	private void addExpense(Role role, String category, int expected) throws Exception {
		send(role, "/expenses", """
				{"date": "2026-12-22", "amount": 10, "category": "%s"}
				""".formatted(category), expected);
	}

	private void send(Role role, String path, String json, int expected) throws Exception {
		mvc.perform(post(home + path).with(signedInAs(role, restaurant.getId()))
			.contentType(MediaType.APPLICATION_JSON)
			.content(json)).andExpect(status().is(expected));
	}

}
