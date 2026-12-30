package com.serveos.account;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface AccountRepository extends JpaRepository<Account, Long> {

	Optional<Account> findByEmail(String email);

	// The lock makes requests for the same account take turns.
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<Account> findWithLockByEmail(String email);

	List<Account> findByRestaurantId(Long restaurantId);

	Optional<Account> findByIdAndRestaurantId(Long id, Long restaurantId);

	boolean existsByEmail(String email);

}
