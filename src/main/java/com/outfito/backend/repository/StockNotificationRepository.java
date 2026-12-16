package com.outfito.backend.repository;

import com.outfito.backend.entity.StockNotification;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockNotificationRepository extends JpaRepository<StockNotification, Long> {
  Optional<StockNotification> findByUserEmailAndProduct_Id(String email, String productId);
  List<StockNotification> findByProduct_IdAndNotifiedAtIsNull(String productId);
  List<StockNotification> findByUserEmailAndNotifiedAtIsNotNullAndReadAtIsNullOrderByNotifiedAtDesc(String email);
  Optional<StockNotification> findByIdAndUserEmail(Long id, String email);
}
