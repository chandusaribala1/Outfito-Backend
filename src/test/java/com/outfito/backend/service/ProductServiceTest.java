package com.outfito.backend.service;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import com.outfito.backend.entity.Product;
import com.outfito.backend.exception.ResourceNotFoundException;
import com.outfito.backend.repository.ProductRepository;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {
  @Mock ProductRepository repository;
  @InjectMocks ProductService service;
  private Product tee, jeans;

  @BeforeEach
  void setUp() {
    tee =
        p(
            "tee",
            "Essential Cotton Tee",
            "Northline",
            "Men",
            "T-shirts",
            "799",
            false,
            List.of("S", "M"));
    jeans =
        p(
            "jeans",
            "Straight Jeans",
            "Blue Standard",
            "Men",
            "Jeans",
            "2199",
            true,
            List.of("30", "32"));
  }

  private Product p(
      String id,
      String name,
      String brand,
      String cat,
      String sub,
      String sale,
      boolean fresh,
      List<String> sizes) {
    return new Product(
        id,
        name,
        brand,
        cat,
        sub,
        "Description",
        new BigDecimal("3000"),
        new BigDecimal(sale),
        new BigDecimal("4.4"),
        sizes,
        "/images/test.jpg",
        fresh,
        true,
        50);
  }

  @Test
  @DisplayName("get_existingId_returnsProduct")
  void get_existingId_returnsProduct() {
    when(repository.findById("tee")).thenReturn(Optional.of(tee));
    var response = service.get("tee");
    assertThat(response.name()).isEqualTo("Essential Cotton Tee");
    assertThat(response.stockQuantity()).isEqualTo(50);
  }

  @Test
  @DisplayName("get_missingId_throwsNotFound")
  void get_missingId_throwsNotFound() {
    when(repository.findById("missing")).thenReturn(Optional.empty());
    ResourceNotFoundException error =
        assertThrows(ResourceNotFoundException.class, () -> service.get("missing"));
    assertThat(error).hasMessage("Product not found.");
  }

  @Test
  @DisplayName("list_caseInsensitiveSearch_returnsMatchingProducts")
  void list_caseInsensitiveSearch_returnsMatchingProducts() {
    when(repository.findAll()).thenReturn(List.of(tee, jeans));
    assertThat(service.list(null, null, "NORTHLINE", null, null, null))
        .extracting("id")
        .containsExactly("tee");
  }

  @Test
  @DisplayName("list_maxPrice_filtersExpensiveProducts")
  void list_maxPrice_filtersExpensiveProducts() {
    when(repository.findAll()).thenReturn(List.of(tee, jeans));
    assertThat(service.list(null, null, null, null, new BigDecimal("1000"), null))
        .extracting("id")
        .containsExactly("tee");
  }

  @Test
  @DisplayName("list_size_filtersUnavailableSizes")
  void list_size_filtersUnavailableSizes() {
    when(repository.findAll()).thenReturn(List.of(tee, jeans));
    assertThat(service.list(null, null, null, "M", null, null))
        .extracting("id")
        .containsExactly("tee");
  }

  @ParameterizedTest
  @ValueSource(strings = {"low", "high", "newest"})
  @DisplayName("list_sortMode_returnsExpectedOrder")
  void list_sortMode_returnsExpectedOrder(String sort) {
    when(repository.findAll()).thenReturn(List.of(tee, jeans));
    var result = service.list(null, null, null, null, null, sort);
    if (sort.equals("low")) assertThat(result).extracting("id").containsExactly("tee", "jeans");
    if (sort.equals("high")) assertThat(result).extracting("id").containsExactly("jeans", "tee");
    if (sort.equals("newest")) assertThat(result.getFirst().id()).isEqualTo("jeans");
  }

  @Test
  @DisplayName("list_noMatches_returnsEmptyList")
  void list_noMatches_returnsEmptyList() {
    when(repository.findAll()).thenReturn(List.of(tee));
    assertThat(service.list(null, null, "unknown", null, null, null)).isEmpty();
  }
}
