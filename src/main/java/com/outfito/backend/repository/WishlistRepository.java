package com.outfito.backend.repository;

import com.outfito.backend.entity.WishlistItem;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WishlistRepository extends JpaRepository<WishlistItem, Long> {
  List<WishlistItem> findByUserEmailOrderByIdAsc(String email);

  Optional<WishlistItem> findByUserEmailAndProductId(String email, String productId);

  void deleteByUserEmailAndProductId(String email, String productId);
}
