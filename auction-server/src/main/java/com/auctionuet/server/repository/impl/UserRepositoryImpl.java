package com.auctionuet.server.repository.impl;

import com.auctionuet.server.model.User;
import com.auctionuet.server.repository.UserRepository;
import com.auctionuet.server.repository.jpa.UserJpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class UserRepositoryImpl implements UserRepository {
	private final UserJpaRepository jpa;

	public UserRepositoryImpl(UserJpaRepository jpa) {
		this.jpa = jpa;
	}

	@Override
	@Transactional
	public User save(User user) {
		if (user.getId() == null || user.getId().isBlank()) {
			user.setId(UUID.randomUUID().toString());
		}
		return jpa.save(user);
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<User> findById(String id) {
		return jpa.findById(id).map(this::touchAssociations);
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<User> findByUsername(String username) {
		return jpa.findByAccount_UsernameIgnoreCase(username).map(this::touchAssociations);
	}

	@Override
	@Transactional(readOnly = true)
	public List<User> findAll() {
		return jpa.findAll().stream().map(this::touchAssociations).toList();
	}

	@Override
	@Transactional
	public void deleteById(String id) {
		jpa.deleteById(id);
	}

	private User touchAssociations(User user) {
		if (user.getAccount() != null) {
			user.getAccount().getUsername();
		}
		if (user.getWallet() != null) {
			user.getWallet().getBalance();
		}
		return user;
	}
}
