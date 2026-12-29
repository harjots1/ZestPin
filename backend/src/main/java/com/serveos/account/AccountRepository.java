package com.serveos.account;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRepository extends JpaRepository<Account, Long> {

	Optional<Account> findByEmail(String email);

	List<Account> findByRestaurantId(Long restaurantId);

	Optional<Account> findByIdAndRestaurantId(Long id, Long restaurantId);

	boolean existsByEmail(String email);

}
