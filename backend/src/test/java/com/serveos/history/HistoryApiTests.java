package com.serveos.history;

import static com.serveos.TestUsers.ownerOf;
import static com.serveos.TestUsers.signedInAs;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import com.jayway.jsonpath.JsonPath;
import com.serveos.TestDatabase;
import com.serveos.account.Role;
import com.serveos.restaurant.Restaurant;
import com.serveos.restaurant.RestaurantRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabase.class)
@Transactional
class HistoryApiTests {

	@Autowired
	MockMvc mvc;

	@Autowired
	RestaurantRepository restaurants;

	@Autowired
	JdbcClient jdbc;

	private Long restaurantId;

	private String home;

	@BeforeEach
	void addRestaurant() {
		restaurantId = restaurants.save(new Restaurant("Test Restaurant")).getId();
		home = "/api/restaurants/" + restaurantId;
	}

	@Test
	void remembersWhoAddedChangedAndRemovedSales() throws Exception {
		Integer id = addSales(Role.STAFF, "805");
		send(put(home + "/daily-sales/" + id), Role.MANAGER, sales("850")).andExpect(status().isOk());
		send(delete(home + "/daily-sales/" + id), Role.OWNER, "").andExpect(status().isNoContent());

		history().andExpect(jsonPath("$", hasSize(3)))
			.andExpect(jsonPath("$[0].action").value("REMOVED"))
			.andExpect(jsonPath("$[0].actorRole").value("OWNER"))
			.andExpect(jsonPath("$[0].oldValues.cardSales").value(850.00))
			.andExpect(jsonPath("$[0].newValues").isEmpty())
			.andExpect(jsonPath("$[1].action").value("CHANGED"))
			.andExpect(jsonPath("$[1].actorRole").value("MANAGER"))
			.andExpect(jsonPath("$[1].oldValues.cardSales").value(805.00))
			.andExpect(jsonPath("$[1].newValues.cardSales").value(850.00))
			.andExpect(jsonPath("$[2].action").value("ADDED"))
			.andExpect(jsonPath("$[2].actorRole").value("STAFF"))
			.andExpect(jsonPath("$[2].actorEmail").value("person@example.com"))
			.andExpect(jsonPath("$[2].newValues.date").value(LocalDate.now().toString()))
			.andExpect(jsonPath("$[2].happenedAt").isNotEmpty());
	}

	@Test
	void remembersExpenses() throws Exception {
		String saved = send(post(home + "/expenses"), Role.MANAGER, """
				{"date": "2026-12-01", "amount": 95.50, "category": "UTILITIES", "item": "Gas"}
				""").andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		Integer id = JsonPath.read(saved, "$.id");
		send(delete(home + "/expenses/" + id), Role.MANAGER, "").andExpect(status().isNoContent());

		history().andExpect(jsonPath("$", hasSize(2)))
			.andExpect(jsonPath("$[0].subject").value("EXPENSE"))
			.andExpect(jsonPath("$[0].action").value("REMOVED"))
			.andExpect(jsonPath("$[0].oldValues.item").value("Gas"))
			.andExpect(jsonPath("$[1].newValues.amount").value(95.50));
	}

	@Test
	void skipsRefusedRequestsAndSavesThatChangeNothing() throws Exception {
		Integer id = addSales(Role.OWNER, "805");
		send(put(home + "/daily-sales/" + id), Role.OWNER, sales("805.0")).andExpect(status().isOk());
		send(put(home + "/daily-sales/" + id), Role.STAFF, sales("1")).andExpect(status().isForbidden());
		send(post(home + "/daily-sales"), Role.OWNER, sales("1")).andExpect(status().isConflict());

		history().andExpect(jsonPath("$", hasSize(1)));
	}

	@Test
	void onlyTheOwnerOfThisRestaurantSeesIt() throws Exception {
		addSales(Role.OWNER, "805");
		Long other = restaurants.save(new Restaurant("Other")).getId();

		mvc.perform(get(home + "/history").with(signedInAs(Role.MANAGER, restaurantId)))
			.andExpect(status().isForbidden());
		mvc.perform(get(home + "/history").with(signedInAs(Role.STAFF, restaurantId)))
			.andExpect(status().isForbidden());
		mvc.perform(get(home + "/history").with(ownerOf(other))).andExpect(status().isForbidden());
		mvc.perform(get("/api/restaurants/" + other + "/history").with(ownerOf(other)))
			.andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void showsOlderEntriesPageByPage() throws Exception {
		jdbc.sql("""
				INSERT INTO audit_log (restaurant_id, actor_email, actor_role, action, subject, new_values)
				SELECT :id, 'person@example.com', 'OWNER', 'ADDED', 'SALES', '{}' FROM generate_series(1, 53)
				""").param("id", restaurantId).update();

		String first = history().andExpect(jsonPath("$", hasSize(History.PAGE_SIZE)))
			.andReturn()
			.getResponse()
			.getContentAsString();
		Integer last = JsonPath.read(first, "$[49].id");
		mvc.perform(get(home + "/history").param("before", last.toString()).with(ownerOf(restaurantId)))
			.andExpect(jsonPath("$", hasSize(3)));
	}

	@ParameterizedTest
	@ValueSource(strings = { "UPDATE audit_log SET actor_email = 'someone.else@example.com'", "DELETE FROM audit_log",
			"TRUNCATE audit_log" })
	void theDatabaseRefusesToRewriteHistory(String sql) {
		assertThatThrownBy(() -> jdbc.sql(sql).update()).hasMessageContaining("append-only");
	}

	private Integer addSales(Role role, String card) throws Exception {
		String saved = send(post(home + "/daily-sales"), role, sales(card)).andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getContentAsString();
		return JsonPath.read(saved, "$.id");
	}

	private static String sales(String card) {
		return """
				{"date": "%s", "cashSales": 400, "cardSales": %s, "deliverySales": 0}
				""".formatted(LocalDate.now(), card);
	}

	private ResultActions send(MockHttpServletRequestBuilder request, Role role, String json) throws Exception {
		return mvc
			.perform(request.with(signedInAs(role, restaurantId)).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private ResultActions history() throws Exception {
		return mvc.perform(get(home + "/history").with(ownerOf(restaurantId))).andExpect(status().isOk());
	}

}
