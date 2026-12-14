package com.outfito.backend.service;

import com.outfito.backend.dto.*;
import com.outfito.backend.entity.Product;
import com.outfito.backend.exception.ResourceNotFoundException;
import com.outfito.backend.repository.ProductRepository;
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
    List<Product> source =
        category == null || category.isBlank()
            ? products.findAll()
            : products.findByCategoryIgnoreCase(category);
    Predicate<Product> filter = p -> true;
    if (subcategory != null && !subcategory.isBlank())
      filter = filter.and(p -> p.getSubcategory().equalsIgnoreCase(subcategory));
    if (search != null && !search.isBlank()) {
      String term = search.toLowerCase();
      filter =
          filter.and(
              p ->
                  (p.getName()
                          + " "
                          + p.getBrand()
                          + " "
                          + p.getCategory()
                          + " "
                          + p.getSubcategory())
                      .toLowerCase()
                      .contains(term));
    }
    if (size != null && !size.isBlank()) filter = filter.and(p -> p.getSizes().contains(size));
    if (maxPrice != null) filter = filter.and(p -> p.getSalePrice().compareTo(maxPrice) <= 0);
    // For a large catalogue these filters should move into the database query.
    Comparator<Product> comparator =
        switch (sort == null ? "" : sort) {
          case "low" -> Comparator.comparing(Product::getSalePrice);
          case "high" -> Comparator.comparing(Product::getSalePrice).reversed();
          case "newest" -> Comparator.comparing(Product::isNewArrival).reversed();
          default -> null;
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
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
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
    current.update(replacement);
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
