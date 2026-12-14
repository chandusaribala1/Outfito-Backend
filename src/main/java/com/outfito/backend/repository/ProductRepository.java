package com.outfito.backend.repository;

import com.outfito.backend.entity.Product;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, String> {
  @org.springframework.data.jpa.repository.Modifying(
      flushAutomatically = true,
      clearAutomatically = true)
  @org.springframework.data.jpa.repository.Query(
      value = "DELETE FROM os.products WHERE id = :id AND vendor_id = :vendorId",
      nativeQuery = true)
  int deleteOwnedProduct(
      @org.springframework.data.repository.query.Param("id") String id,
      @org.springframework.data.repository.query.Param("vendorId") Long vendorId);

  List<Product> findByCategoryIgnoreCase(String category);

  List<Product> findByVendor_IdOrderByCreatedAtDesc(Long vendorId);

  long countByVendor_Id(Long vendorId);

  java.util.Optional<Product> findByIdAndVendor_Id(String id, Long vendorId);
}
