package com.auctionuet.server.repository.jpa;

import com.auctionuet.server.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserJpaRepository extends JpaRepository<User, String> {
	Optional<User> findByAccount_UsernameIgnoreCase(String username);
}
