package com.serveos.account;

import com.serveos.restaurant.Restaurant;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "accounts")
public class Account {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	// Many accounts can belong to one restaurant.
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "restaurant_id")
	private Restaurant restaurant;

	private String email;

	private String passwordHash;

	protected Account() {
	}

	public Account(Restaurant restaurant, String email, String passwordHash) {
		this.restaurant = restaurant;
		this.email = email;
		this.passwordHash = passwordHash;
	}

	public Restaurant getRestaurant() {
		return restaurant;
	}

	public String getEmail() {
		return email;
	}

	public String getPasswordHash() {
		return passwordHash;
	}

}
