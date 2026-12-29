package com.serveos.account;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import jakarta.persistence.LockModeType;

public interface InviteRepository extends JpaRepository<Invite, Long> {

	List<Invite> findByRestaurantIdAndExpiresAtAfterOrderByIdDesc(Long restaurantId, Instant now);

	Optional<Invite> findByIdAndRestaurantId(Long id, Long restaurantId);

	Optional<Invite> findByTokenHashAndExpiresAtAfter(String tokenHash, Instant now);

	// The lock makes a second person using the same link wait, and by then the invite is gone.
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<Invite> findWithLockByTokenHashAndExpiresAtAfter(String tokenHash, Instant now);

	void deleteByExpiresAtBefore(Instant now);

}
