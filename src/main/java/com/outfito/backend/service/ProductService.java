package com.outfito.backend.service;

import com.outfito.backend.dto.*;
import com.outfito.backend.entity.Product;
import com.outfito.backend.exception.ResourceNotFoundException;
import com.outfito.backend.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductService {
  private final ProductRepository products;
  private final StockNotificationService stockNotifications;

  @Transactional(readOnly = true)
  public Page<ProductResponse> inventory(String search, Pageable pageable) {
    return inventory(search, "", pageable);
  }

  @Transactional(readOnly = true)
  public Page<ProductResponse> inventory(String search, String category, Pageable pageable) {
    var page = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by("id"));

    if (search.isBlank()) {
      return (category.isBlank() ? products.findAll(page) : products.findByCategoryIgnoreCase(category, page))
          .map(ProductResponse::from);
    }
    var candidates = category.isBlank() ? products.inventoryCandidates() : products.inventoryCandidates(category);
    var matches = new ProductSearch(search).ranked(candidates, true);
    int start = (int) Math.min(page.getOffset(), matches.size());
    int end = (int) Math.min((long) start + page.getPageSize(), matches.size());
    return new org.springframework.data.domain.PageImpl<>(matches.subList(start, end), page, matches.size())
        .map(ProductResponse::from);
  }

  @Transactional(
      readOnly =
          true) // LEARNING NOTE: streams, Predicate.and, Comparator.comparing and map references
  // keep catalogue filtering readable.
  public List<ProductResponse> list(
      String category,
      String subcategory,
      String search,
      String size,
      BigDecimal maxPrice,
      String sort) {
    String key = category == null ? "" : category.strip().toLowerCase(java.util.Locale.ROOT);
    List<String> legacy = switch (key) {
      case "footwear" -> List.of("shoes", "footwear", "kids footwear");
      case "accessories" -> List.of("accessories", "handbags");
      default -> List.of();
    };
    List<Product> source = key.isEmpty() ? products.findAll()
        : products.department(ProductSearch.departments(key), legacy,
            key.equals("appliances") ? ProductSearch.APPLIANCE_TYPES : List.of());
    Predicate<Product> filter = p -> true;
    if (subcategory != null && !subcategory.isBlank())
      filter = filter.and(p -> p.getSubcategory().equalsIgnoreCase(subcategory));
    source = new ProductSearch(search).ranked(source, false);
    if (size != null && !size.isBlank()) filter = filter.and(p -> p.getSizes().contains(size));
    if (maxPrice != null) filter = filter.and(p -> p.getSalePrice().compareTo(maxPrice) <= 0);
    // For a large catalogue these filters should move into the database query.
    Comparator<Product> comparator =
        switch (sort == null ? "" : sort) {
          case "low" -> Comparator.comparing(Product::getSalePrice);
          case "high" -> Comparator.comparing(Product::getSalePrice).reversed();
          case "newest" -> Comparator.comparing(Product::isNewArrival).reversed();
          default -> key.isEmpty() && (search == null || search.isBlank())
              ? Comparator.comparing(Product::isFeatured).reversed() : null;
        };
    var stream = source.stream().filter(filter);
    return (comparator == null ? stream : stream.sorted(comparator))
        .map(ProductResponse::from)
        .toList();
  }

  @Transactional(readOnly = true)
  public ProductResponse get(String id) {
    return products
        .findById(id)
        .map(ProductResponse::from)
        .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
  }

  @Transactional
  public ProductResponse create(AdminProductRequest r) {
    return ProductResponse.from(products.save(product(r)));
  }

  @Transactional
  public ProductResponse update(String id, AdminProductRequest r) {
    Product current =
        products
            .findByIdForUpdate(id)
            .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
    int oldStock = current.getStockQuantity();
    // LEARNING NOTE: Optional.ofNullable keeps omitted flags unchanged during a partial admin
    // update.
    boolean featured = Optional.ofNullable(r.featured()).orElse(current.isFeatured());
    boolean newArrival = Optional.ofNullable(r.isNew()).orElse(current.isNewArrival());
    Product replacement =
        new Product(
            id,
            r.name(),
            r.brand(),
            r.category(),
            r.subcategory(),
            r.description(),
            r.price(),
            r.salePrice(),
            r.rating(),
            r.sizes(),
            r.image(),
            newArrival,
            featured,
            r.stockQuantity());
    replacement.setDeliveryDays(current.getDeliveryDays());
    current.update(replacement);
    if (r.stockQuantity() > oldStock && stockNotifications != null)
      stockNotifications.publishIfAvailable(current);
    return ProductResponse.from(current);
  }

  @Transactional
  public void delete(String id) {
    Product p =
        products
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
    products.delete(p);
  }

  private Product product(AdminProductRequest r) {
    return new Product(
        r.id(),
        r.name(),
        r.brand(),
        r.category(),
        r.subcategory(),
        r.description(),
        r.price(),
        r.salePrice(),
        r.rating(),
        r.sizes(),
        r.image(),
        Boolean.TRUE.equals(r.isNew()),
        Boolean.TRUE.equals(r.featured()),
        r.stockQuantity());
  }
}
