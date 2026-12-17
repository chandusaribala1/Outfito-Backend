package com.outfito.backend.repository;

import com.outfito.backend.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, String> {
  @Query("""
      select p from Product p left join p.vendor v
      where :term = ''
         or locate(lower(:term), lower(p.id)) > 0
         or locate(lower(:term), lower(p.name)) > 0
         or locate(lower(:term), lower(p.brand)) > 0
         or locate(lower(:term), lower(p.category)) > 0
         or locate(lower(:term), lower(p.subcategory)) > 0
         or locate(lower(:term), lower(v.fullName)) > 0
         or locate(lower(:term), case when p.stockQuantity <= 0 then 'out of stock'
                                       when p.stockQuantity <= 5 then 'few items left low stock'
                                       else 'in stock' end) > 0
      """)
  Page<Product> searchInventory(@Param("term") String term, Pageable pageable);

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

  List<Product> findByCategoryIgnoreCase(String category);

  List<Product> findByVendor_IdOrderByCreatedAtDesc(Long vendorId);

  long countByVendor_Id(Long vendorId);

  java.util.Optional<Product> findByIdAndVendor_Id(String id, Long vendorId);

  @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
  @org.springframework.data.jpa.repository.Query("select p from Product p where p.id = :id and p.vendor.id = :vendorId")
  java.util.Optional<Product> findByIdAndVendor_IdForUpdate(
      @org.springframework.data.repository.query.Param("id") String id,
      @org.springframework.data.repository.query.Param("vendorId") Long vendorId);
}
