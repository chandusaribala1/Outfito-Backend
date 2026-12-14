package com.outfito.backend.repository;

import com.outfito.backend.entity.User;
import com.outfito.backend.entity.User.Role;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
  Optional<User> findByEmail(String email);

  long countByRole(Role role);

  long countByRoleAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
      Role role, Instant start, Instant end);

  java.util.List<User> findAllByRoleOrderByCreatedAtDesc(Role role);
}
