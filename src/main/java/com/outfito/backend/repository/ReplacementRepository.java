package com.outfito.backend.repository;

import com.outfito.backend.entity.ReplacementRecord;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReplacementRepository extends JpaRepository<ReplacementRecord, Long> {
  boolean existsByItem_Id(Long itemId);
  java.util.Optional<com.outfito.backend.entity.ReplacementRecord> findByItem_Id(Long itemId);
  java.util.List<com.outfito.backend.entity.ReplacementRecord> findAllByItem_IdIn(java.util.Collection<Long> itemIds);
  long countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant start, Instant end);
}
