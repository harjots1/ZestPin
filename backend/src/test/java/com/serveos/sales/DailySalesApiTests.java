package com.serveos.sales;

import static org.hamcrest.Matchers.hasSize;
import static com.serveos.TestUsers.ownerOf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.serveos.TestDatabase;
import com.serveos.restaurant.Restaurant;
import com.serveos.restaurant.RestaurantRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabase.class)
@Transactional
class DailySalesApiTests {

	@Autowired
	MockMvc mvc;

	@Autowired
	RestaurantRepository restaurants;

	@Autowired
	DailySalesRepository dailySales;

	@Test
	void savesAndListsADay() throws Exception {
		Long id = newRestaurant("Test Restaurant");

		addSales(id, "850.00").andExpect(status().isCreated());

		mvc.perform(get("/api/restaurants/{id}/daily-sales", id).with(ownerOf(id)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(1)))
			.andExpect(jsonPath("$[0].cashSales").value(0.00))
			.andExpect(jsonPath("$[0].cardSales").value(850.00))
			.andExpect(jsonPath("$[0].deliverySales").value(210.50));
	}

	@Test
	void rejectsTheSameDayTwice() throws Exception {
		Long id = newRestaurant("Test Restaurant");

		addSales(id, "850.00").andExpect(status().isCreated());
		addSales(id, "850.00").andExpect(status().isConflict());
	}

	@Test
	void letsTwoRestaurantsUseTheSameDayWithoutMixingData() throws Exception {
		Long first = newRestaurant("First");
		Long second = newRestaurant("Second");
		addSales(first, "100.00").andExpect(status().isCreated());
		addSales(second, "200.00").andExpect(status().isCreated());

		mvc.perform(get("/api/restaurants/{id}/daily-sales", second).with(ownerOf(second)))
			.andExpect(jsonPath("$", hasSize(1)))
			.andExpect(jsonPath("$[0].cardSales").value(200.00));
	}

	@Test
	void rejectsNegativeSales() throws Exception {
		addSales(newRestaurant("Test Restaurant"), "-1.00").andExpect(status().isBadRequest());
	}

	@Test
	void returnsNotFoundForAnUnknownRestaurant() throws Exception {
		addSales(999_999L, "10.00").andExpect(status().isNotFound());
	}

	@Test
	void deletesSalesOnlyForTheirOwnRestaurant() throws Exception {
		Long owner = newRestaurant("Owner");
		Long other = newRestaurant("Other");
		addSales(owner, "850.00").andExpect(status().isCreated());
		Long salesId = dailySales.findByRestaurantIdOrderBySaleDateDesc(owner).getFirst().getId();

		mvc.perform(delete("/api/restaurants/{id}/daily-sales/{salesId}", other, salesId).with(ownerOf(other)))
			.andExpect(status().isNotFound());
		mvc.perform(delete("/api/restaurants/{id}/daily-sales/{salesId}", owner, salesId).with(ownerOf(owner)))
			.andExpect(status().isNoContent());
		// The day is free again, so the corrected numbers can be added.
		addSales(owner, "900.00").andExpect(status().isCreated());
	}

	@Test
	void changesADayOfSales() throws Exception {
		Long owner = newRestaurant("Owner");
		Long other = newRestaurant("Other");
		addSales(owner, "850.00").andExpect(status().isCreated());
		Long salesId = dailySales.findByRestaurantIdOrderBySaleDateDesc(owner).getFirst().getId();

		changeSales(owner, salesId, "2026-12-22", "900.00").andExpect(status().isOk())
			.andExpect(jsonPath("$.total").value(1110.50));
		changeSales(owner, salesId, "2026-12-21", "900.00").andExpect(status().isOk())
			.andExpect(jsonPath("$.date").value("2026-12-21"));
		changeSales(owner, salesId, "2026-12-21", "-1").andExpect(status().isBadRequest());
		changeSales(other, salesId, "2026-12-21", "1.00").andExpect(status().isNotFound());
	}

	@Test
	void doesNotMoveSalesOntoADayThatHasSales() throws Exception {
		Long id = newRestaurant("Test Restaurant");
		addSales(id, "850.00").andExpect(status().isCreated());
		Long salesId = dailySales.findByRestaurantIdOrderBySaleDateDesc(id).getFirst().getId();
		changeSales(id, salesId, "2026-12-21", "850.00").andExpect(status().isOk());
		addSales(id, "100.00").andExpect(status().isCreated());

		changeSales(id, salesId, "2026-12-22", "850.00").andExpect(status().isConflict());
	}

	private ResultActions changeSales(Long restaurantId, Long salesId, String date, String cardSales)
			throws Exception {
		String json = """
				{"date": "%s", "cashSales": 0, "cardSales": %s, "deliverySales": 210.50}
				""".formatted(date, cardSales);

		return mvc.perform(put("/api/restaurants/{id}/daily-sales/{salesId}", restaurantId, salesId)
			.with(ownerOf(restaurantId))
			.contentType(MediaType.APPLICATION_JSON)
			.content(json));
	}

	private Long newRestaurant(String name) {
		return restaurants.save(new Restaurant(name)).getId();
	}

	private ResultActions addSales(Long restaurantId, String cardSales) throws Exception {
		String json = """
				{"date": "2026-12-22", "cashSales": 0, "cardSales": %s, "deliverySales": 210.50}
				""".formatted(cardSales);

		return mvc.perform(post("/api/restaurants/{id}/daily-sales", restaurantId).with(ownerOf(restaurantId))
			.contentType(MediaType.APPLICATION_JSON)
			.content(json));
	}

}
