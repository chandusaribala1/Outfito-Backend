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
    var page = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by("id"));
    return products.searchInventory(search.strip(), page).map(ProductResponse::from);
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
    List<Product> source =
        category == null || category.isBlank()
            ? products.findAll()
            : products.findByCategoryIgnoreCase(category);
    Predicate<Product> filter = p -> true;
    if (subcategory != null && !subcategory.isBlank())
      filter = filter.and(p -> p.getSubcategory().equalsIgnoreCase(subcategory));
    if (search != null && !search.isBlank()) {
      String term = search.toLowerCase().trim();
      var terms = searchTerms(term);
      filter =
          filter.and(
              p ->
                  terms.stream().anyMatch(alias -> fuzzyContains(
                      (p.getName()
                          + " "
                          + p.getBrand()
                          + " "
                          + p.getCategory()
                          + " "
                          + p.getSubcategory()
                          + " "
                          + p.getDescription()).toLowerCase(), alias)));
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

  private List<String> searchTerms(String query) {
    String normalized = query.replaceAll("[^a-z0-9 ]", " ").trim();
    var terms = new java.util.LinkedHashSet<String>();
    for (String token : normalized.split("\\s+")) {
      if (token.matches("phant|pant|pants|trouser|trousers"))
        terms.addAll(List.of("pant", "jean", "trouser", "jogger", "chino"));
      else if (!token.isBlank()) terms.add(token);
    }
    return List.copyOf(terms);
  }

  private boolean fuzzyContains(String text, String term) {
    if (text.contains(term)) return true;
    if (term.length() < 4) return false;
    for (String word : text.split("[^a-z0-9]+")) {
      if (Math.abs(word.length() - term.length()) <= 1 && editDistanceAtMostOne(word, term))
        return true;
    }
    return false;
  }

  private boolean editDistanceAtMostOne(String left, String right) {
    int i = 0, j = 0, edits = 0;
    while (i < left.length() && j < right.length()) {
      if (left.charAt(i) == right.charAt(j)) { i++; j++; continue; }
      if (++edits > 1) return false;
      if (left.length() > right.length()) i++;
      else if (right.length() > left.length()) j++;
      else { i++; j++; }
    }
    return edits + left.length() - i + right.length() - j <= 1;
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
