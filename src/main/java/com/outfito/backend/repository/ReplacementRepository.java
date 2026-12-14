package com.outfito.backend.repository;

import com.outfito.backend.entity.ReplacementRecord;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReplacementRepository extends JpaRepository<ReplacementRecord, Long> {
  long countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant start, Instant end);
}
