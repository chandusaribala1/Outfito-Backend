package com.outfito.backend.repository;

import com.outfito.backend.entity.LoginEvent;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LoginEventRepository extends JpaRepository<LoginEvent, Long> {
  @Query(
      "select count(distinct e.user.id) from LoginEvent e where e.user.role = :role and"
          + " e.loggedInAt >= :start and e.loggedInAt < :end")
  long countDistinctCustomersBetween(
      @Param("start") Instant start,
      @Param("end") Instant end,
      @Param("role") com.outfito.backend.entity.User.Role role);
}
