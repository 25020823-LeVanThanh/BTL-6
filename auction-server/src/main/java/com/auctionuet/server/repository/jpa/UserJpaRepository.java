package com.auctionuet.server.repository.jpa;

import com.auctionuet.server.model.Role;
import com.auctionuet.server.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserJpaRepository extends JpaRepository<User, String> {
	Optional<User> findByAccount_UsernameIgnoreCase(String username);

	Optional<User> findByAccount_UsernameIgnoreCaseAndRole(String username, Role role);

	List<User> findByAccount_UsernameStartingWithIgnoreCase(String usernamePrefix);
}
