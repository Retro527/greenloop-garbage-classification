package com.greenloop.repository;

import com.greenloop.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);
    List<User> findByRoleAndStatus(String role, Integer status);
    List<User> findAllByOrderByCreatedAtDesc();
}
