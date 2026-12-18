package com.outfito.backend.repository;

import com.outfito.backend.entity.Product;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, String> {
  @Query("select p from Product p left join fetch p.vendor order by p.id")
  List<Product> inventoryCandidates();

  @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
  @org.springframework.data.jpa.repository.Query("select p from Product p where p.id = :id")
  java.util.Optional<Product> findByIdForUpdate(
      @org.springframework.data.repository.query.Param("id") String id);
  @org.springframework.data.jpa.repository.Modifying(
      flushAutomatically = true,
      clearAutomatically = true)
  @org.springframework.data.jpa.repository.Query(
      value = "DELETE FROM os.products WHERE id = :id AND vendor_id = :vendorId",
      nativeQuery = true)
  int deleteOwnedProduct(
      @org.springframework.data.repository.query.Param("id") String id,
      @org.springframework.data.repository.query.Param("vendorId") Long vendorId);

  @Query("select p from Product p where lower(p.category) in :categories or "
      + "(lower(p.category) in ('men','women','kids') and lower(p.subcategory) in :legacy) or "
      + "(lower(p.category) in ('electronics','cleaning') and lower(p.subcategory) in :appliances)")
  List<Product> department(
      @org.springframework.data.repository.query.Param("categories") List<String> categories,
      @org.springframework.data.repository.query.Param("legacy") List<String> legacy,
      @org.springframework.data.repository.query.Param("appliances") List<String> appliances);

  @Query("select p from Product p left join fetch p.vendor where lower(p.category) = lower(:category) order by p.id")
  List<Product> inventoryCandidates(
      @org.springframework.data.repository.query.Param("category") String category);

  org.springframework.data.domain.Page<Product> findByCategoryIgnoreCase(
      String category, org.springframework.data.domain.Pageable pageable);

  List<Product> findByVendor_IdAndCategoryIgnoreCaseOrderByCreatedAtDesc(Long vendorId, String category);

  List<Product> findByVendor_IdOrderByCreatedAtDesc(Long vendorId);

  long countByVendor_Id(Long vendorId);

  java.util.Optional<Product> findByIdAndVendor_Id(String id, Long vendorId);

  @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
  @org.springframework.data.jpa.repository.Query("select p from Product p where p.id = :id and p.vendor.id = :vendorId")
  java.util.Optional<Product> findByIdAndVendor_IdForUpdate(
      @org.springframework.data.repository.query.Param("id") String id,
      @org.springframework.data.repository.query.Param("vendorId") Long vendorId);
}
