package com.serveos.account;

import java.time.Instant;

import com.serveos.restaurant.Restaurant;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

// An invite link that hasn't been used yet. Using it deletes it.
@Entity
@Table(name = "invites")
public class Invite {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "restaurant_id")
	private Restaurant restaurant;

	@Enumerated(EnumType.STRING)
	private Role role;

	private String tokenHash;

	private Instant expiresAt;

	protected Invite() {
	}

	public Invite(Restaurant restaurant, Role role, String tokenHash, Instant expiresAt) {
		this.restaurant = restaurant;
		this.role = role;
		this.tokenHash = tokenHash;
		this.expiresAt = expiresAt;
	}

	public Long getId() {
		return id;
	}

	public Restaurant getRestaurant() {
		return restaurant;
	}

	public Role getRole() {
		return role;
	}

	public Instant getExpiresAt() {
		return expiresAt;
	}

}
