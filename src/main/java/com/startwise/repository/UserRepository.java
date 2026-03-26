package com.startwise.repository;

import com.startwise.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmailIgnoreCase(String email);

    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findBySessionTokenAndSessionExpiresAtAfter(String sessionToken, LocalDateTime sessionExpiresAt);
}
