package com.outfito.backend.repository;

import com.outfito.backend.entity.OrderEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {
  String MATCH_ORDER = """
        (locate(:term, cast(o.id as string)) > 0
          or locate(lower(:term), lower(o.shipFullName)) > 0
          or locate(lower(:term), lower(o.user.fullName)) > 0
          or locate(lower(:term), lower(o.user.email)) > 0
          or locate(lower(:term), lower(cast(o.status as string))) > 0
          or locate(lower(:term), lower(i.name)) > 0
          or locate(lower(:term), lower(cast(i.trackingStatus as string))) > 0
          or exists (select r.id from ReturnRecord r where r.item = i and
              (locate(:term, cast(r.id as string)) > 0
               or locate(lower(:term), lower(r.status)) > 0
               or locate(lower(:term), concat('return ', cast(r.id as string))) > 0
               or locate(lower(:term), concat('return ', lower(r.status))) > 0
               or locate(lower(:term), concat('return ', lower(i.name))) > 0
               or locate(lower(:term), concat('return order ', cast(o.id as string))) > 0))
          or exists (select r.id from ReplacementRecord r where r.item = i and
              (locate(:term, cast(r.id as string)) > 0
               or locate(lower(:term), lower(r.status)) > 0
               or locate(lower(:term), concat('replacement ', cast(r.id as string))) > 0
               or locate(lower(:term), concat('replacement ', lower(r.status))) > 0
               or locate(lower(:term), concat('replacement ', lower(i.name))) > 0
               or locate(lower(:term), concat('replacement order ', cast(o.id as string))) > 0)))
      """;

  @Query("select distinct o from OrderEntity o join o.items i where i.vendor.id = :vendorId and " + MATCH_ORDER)
  Page<OrderEntity> searchVendor(@Param("vendorId") Long vendorId, @Param("term") String term, Pageable pageable);

  @Query("select distinct o from OrderEntity o left join o.items i where " + MATCH_ORDER)
  Page<OrderEntity> searchAdmin(@Param("term") String term, Pageable pageable);

  @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
  @Query("select o from OrderEntity o where o.id = :id ")
  Optional<OrderEntity> findByIdForUpdate(@Param("id") Long id);
  List<OrderEntity> findByUserEmailOrderByCreatedAtDesc(String email);

  Optional<OrderEntity> findByIdAndUserEmail(Long id, String email);

  @Modifying
  @Query("update OrderItemEntity item set item.vendor = null where item.vendor.id = :vendorId")
  int clearVendorFromOrderItems(@Param("vendorId") Long vendorId);

  long countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant start, Instant end);

  @Query(
      "select coalesce(sum(o.total), 0) from OrderEntity o where o.paymentStatus = 'PAID' and"
          + " o.createdAt >= :start and o.createdAt < :end")
  BigDecimal sumPaidBetween(@Param("start") Instant start, @Param("end") Instant end);

  @Query(value = "select distinct o from OrderEntity o join o.items i where i.vendor.id = :vendorId",
      countQuery = "select count(distinct o.id) from OrderEntity o join o.items i where i.vendor.id = :vendorId")
  org.springframework.data.domain.Page<OrderEntity> findVendorOrders(
      @Param("vendorId") Long vendorId, org.springframework.data.domain.Pageable pageable);

  @Query(
      "select count(distinct o.id) from OrderEntity o join o.items i where i.vendor.id = :vendorId")
  long countVendorOrders(@Param("vendorId") Long vendorId);

  @Query(
      "select coalesce(sum(i.salePrice * i.quantity), 0) from OrderEntity o join o.items i where"
          + " i.vendor.id = :vendorId and o.paymentStatus = 'PAID'")
  BigDecimal sumVendorPaidSales(@Param("vendorId") Long vendorId);

  @Query(
      "select count(distinct o.id) from OrderEntity o join o.items i where i.vendor.id = :vendorId"
          + " and o.createdAt >= :start and o.createdAt < :end")
  long countVendorOrdersBetween(
      @Param("vendorId") Long vendorId, @Param("start") Instant start, @Param("end") Instant end);

  @Query(
      "select coalesce(sum(i.salePrice * i.quantity), 0) from OrderEntity o join o.items i where"
          + " i.vendor.id = :vendorId and o.paymentStatus = 'PAID' and o.createdAt >= :start and"
          + " o.createdAt < :end")
  BigDecimal sumVendorPaidSalesBetween(
      @Param("vendorId") Long vendorId, @Param("start") Instant start, @Param("end") Instant end);
}
