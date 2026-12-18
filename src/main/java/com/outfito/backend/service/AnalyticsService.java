package com.outfito.backend.service;

import com.outfito.backend.entity.User;
import com.outfito.backend.repository.OrderRepository;
import java.time.Clock;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AnalyticsService {
  private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");
  private static final int LOW_STOCK = 5;
  private final EntityManager db;
  private final VendorService vendors;

  private final OrderRepository orderRepository;
  private final Clock clock;

  public AnalyticsService(EntityManager db, VendorService vendors, OrderRepository orders, Clock clock) {
    this.orderRepository = orders;
    this.clock = clock;
    this.db = db;
    this.vendors = vendors;
  }

  public record Summary(long products, long lowStock, long totalOrders, BigDecimal revenue,
      Map<String, Long> vendors, Map<LocalDate, Long> orders, Map<LocalDate, BigDecimal> sales,
      Map<String, Long> performance, Map<String, Long> shipping, Map<String, BigDecimal> categories,
      long returns, long replacements, Long ordersToday, BigDecimal paymentsToday) {}

  public Summary vendor(String email, LocalDate from, LocalDate to) {
    return summarize(from, to, vendors.approvedVendor(email).getId());
  }

  public Summary admin(LocalDate from, LocalDate to) {
    return summarize(from, to, null);
  }

  private Summary summarize(LocalDate from, LocalDate to, Long vendor) {
    if (from.isAfter(to) || from.plusYears(1).isBefore(to)) {
      throw new IllegalArgumentException("Select a range of up to one year.");
    }
    boolean admin = vendor == null;
    Map<String, Long> approvals = new LinkedHashMap<>();
    if (admin) {
      db.createQuery("select u.vendorStatus, count(u) from User u where u.role = :role "
              + "group by u.vendorStatus", Object[].class)
          .setParameter("role", User.Role.VENDOR).getResultList()
          .forEach(row -> approvals.put(row[0] == null ? "UNKNOWN" : row[0].toString(), (Long) row[1]));
    }
    long products = admin ? count("Product", vendor, null)
        : count("Product p where p.vendor.id = :vendor", vendor, null);
    long lowStock = admin ? 0 : db.createQuery(
        "select count(p) from Product p where p.vendor.id = :vendor and p.stockQuantity <= :limitStock",
        Long.class).setParameter("vendor", vendor).setParameter("limitStock", LOW_STOCK)
        .getSingleResult();

    Map<LocalDate, Long> orders = new LinkedHashMap<>();
    Map<LocalDate, BigDecimal> sales = new LinkedHashMap<>();
    from.datesUntil(to.plusDays(1)).forEach(day -> {
      orders.put(day, 0L);
      sales.put(day, BigDecimal.ZERO);
    });
    Map<String, Long> performance = new LinkedHashMap<>();
    Map<String, Long> shipping = new LinkedHashMap<>();
    Map<String, BigDecimal> categories = new LinkedHashMap<>();
    Period period = new Period(from, to);
    // Group only visible lines. A mixed order contributes once to order totals.
    String query = """
        select o.id, o.createdAt, o.paymentStatus, o.total, o.status,
               i.trackingStatus, i.category, sum(i.salePrice * i.quantity), count(i)
        from OrderEntity o left join o.items i
        where o.createdAt >= :start and o.createdAt < :end
        """ + (admin ? "" : " and i.vendor.id = :vendor ") + """
        group by o.id, o.createdAt, o.paymentStatus, o.total, o.status, i.trackingStatus, i.category
        order by o.id
        """;
    Long previous = null;
    String status = null;
    try (var rows = bind(db.createQuery(query, Object[].class), vendor, period).getResultStream()) {
      var iterator = rows.iterator();
      while (iterator.hasNext()) {
        Object[] row = iterator.next();
        LocalDate day = ((java.time.Instant) row[1]).atZone(ZONE).toLocalDate();
        boolean paid = "PAID".equals(row[2]);
        String tracking = String.valueOf(row[5] == null ? row[4] : row[5]);
        if ("CANCELLED".equals(String.valueOf(row[4]))) tracking = "CANCELLED";
        String current = admin ? row[4].toString() : tracking;
        if (!row[0].equals(previous)) {
          if (previous != null) performance.merge(status, 1L, Long::sum);
          previous = (Long) row[0];
          status = current;
          orders.merge(day, 1L, Long::sum);
          if (paid && admin) sales.merge(day, (BigDecimal) row[3], BigDecimal::add);
        } else if (!current.equals(status)) {
          status = "PROCESSING";
        }
        shipping.merge(tracking, (Long) row[8], Long::sum);
        if (paid && row[7] != null) {
          BigDecimal amount = (BigDecimal) row[7];
          categories.merge(row[6] == null ? "Other" : row[6].toString(), amount, BigDecimal::add);
          if (!admin) sales.merge(day, amount, BigDecimal::add);
        }
      }
    }
    if (previous != null) performance.merge(status, 1L, Long::sum);
    if (performance.containsKey("CONFIRMED")) {
      performance.merge("PROCESSING", performance.remove("CONFIRMED"), Long::sum);
    }
    String conditions = " r where r.createdAt >= :start and r.createdAt < :end"
        + (admin ? "" : " and r.item.vendor.id = :vendor");
    LocalDate today = LocalDate.now(clock.withZone(ZONE));
    Long ordersToday = orders.get(today);
    BigDecimal paymentsToday = sales.get(today);
    if (admin && ordersToday == null) {
      var start = today.atStartOfDay(ZONE).toInstant();
      var end = today.plusDays(1).atStartOfDay(ZONE).toInstant();
      ordersToday = orderRepository.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(start, end);
      paymentsToday = orderRepository.sumPaidBetween(start, end);
    }
    return new Summary(products, lowStock, orders.values().stream().mapToLong(Long::longValue).sum(),
        sales.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add), approvals, orders, sales,
        performance, shipping, categories, count("ReturnRecord" + conditions, vendor, period),
        count("ReplacementRecord" + conditions, vendor, period), ordersToday, paymentsToday);
  }

  private record Period(LocalDate from, LocalDate to) {}

  private long count(String source, Long vendor, Period period) {
    return bind(db.createQuery("select count(*) from " + source, Long.class), vendor, period)
        .getSingleResult();
  }

  private <T> TypedQuery<T> bind(TypedQuery<T> query, Long vendor, Period period) {
    if (vendor != null) query.setParameter("vendor", vendor);
    if (period != null) {
      query.setParameter("start", period.from.atStartOfDay(ZONE).toInstant());
      query.setParameter("end", period.to.plusDays(1).atStartOfDay(ZONE).toInstant());
    }
    return query;
  }
}
