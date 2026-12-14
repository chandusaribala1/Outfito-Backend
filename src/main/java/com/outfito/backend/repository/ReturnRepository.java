package com.outfito.backend.repository;

import com.outfito.backend.entity.ReturnRecord;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReturnRepository extends JpaRepository<ReturnRecord, Long> {
  long countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant start, Instant end);
}
