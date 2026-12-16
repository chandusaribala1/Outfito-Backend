package com.outfito.backend.repository;

import com.outfito.backend.entity.ReturnRecord;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReturnRepository extends JpaRepository<ReturnRecord, Long> {
  boolean existsByItem_Id(Long itemId);
  java.util.Optional<com.outfito.backend.entity.ReturnRecord> findByItem_Id(Long itemId);
  java.util.List<com.outfito.backend.entity.ReturnRecord> findAllByItem_IdIn(java.util.Collection<Long> itemIds);
  long countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant start, Instant end);
}
