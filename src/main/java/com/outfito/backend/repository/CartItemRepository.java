package com.outfito.backend.repository;

import com.outfito.backend.entity.CartItemEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CartItemRepository extends JpaRepository<CartItemEntity, Long> {
  List<CartItemEntity> findByUserEmailOrderByIdAsc(String email);

  Optional<CartItemEntity> findByIdAndUserEmail(Long id, String email);

  Optional<CartItemEntity> findByUserEmailAndProductIdAndSize(
      String email, String productId, String size);

  void deleteByUserEmail(String email);
//flishautonatically=syncronize the pending changes before executing query
  @org.springframework.data.jpa.repository.Modifying(flushAutomatically = true)
  @org.springframework.data.jpa.repository.Query(
      "delete from CartItemEntity c where c.product.id = :productId")
  int deleteAllByProduct_Id(
      @org.springframework.data.repository.query.Param("productId") String productId);
}
