package com.outfito.backend.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.outfito.backend.entity.Product;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ProductSearchTest {
  private Product item(String name, String category, String sub, String description) {
    return new Product(name, name, "Studio", category, sub, description, BigDecimal.TEN,
        BigDecimal.ONE, BigDecimal.ONE, List.of("M"), "image", false, false, 10);
  }

  private final List<Product> catalog = List.of(
      item("Black pants","Men","Trousers",""),
      item("Blue jeans","Men","Jeans",""),
      item("Black pants","Women","Trousers",""),
      item("Silk dress","Women","Dresses",""),
      item("Pink dress","Kids","Girls Clothing",""),
      item("White shirt","Kids","Boys Clothing",""),
      item("Blue shirt","Kids","Girls Clothing",""),
      item("Black sneakers","Women","Footwear",""),
      item("Wooden toys","Kids","Toys",""),
      item("Red top","Women","Tops",""),
      item("Crop top","Women","Tops","Pair with jeans"),
      item("Black shirt","Men","Shirts","Goes with black pants"));

  @org.junit.jupiter.api.Test
  void ranksBeforePaginatingInventory() {
    var repository = org.mockito.Mockito.mock(com.outfito.backend.repository.ProductRepository.class);
    org.mockito.Mockito.when(repository.inventoryCandidates()).thenReturn(catalog);
    var service = new ProductService(repository, null);
    var page = service.inventory("pants for men", org.springframework.data.domain.PageRequest.of(1, 1));
    assertThat(page.getTotalElements()).isEqualTo(2);
    assertThat(page.getContent()).extracting(item -> item.name()).containsExactly("Blue jeans");
  }

  @org.junit.jupiter.api.Test
  void suggestsCorrectionsAndRequiresAllFilters() {
    assertThat(new ProductSearch(" Phant  FOR Men ").suggestions()).startsWith("pant for men");
    assertThat(new ProductSearch("studio jeans size L").ranked(catalog, false)).isEmpty();
    assertThat(new ProductSearch("jeans under 1").ranked(catalog, false)).isEmpty();
    assertThat(new ProductSearch("studio jeans size M under 2").ranked(catalog, false)).hasSize(1);
  }

  @ParameterizedTest
  @CsvSource({
      "mobile cover,Clear phone case",
      "laptop bag,Travel backpack",
      "fridge,Double door refrigerator",
      "washing machine,Front loader",
      "wooden bed,Oak bed",
      "kitchen items,Storage jars|Measuring spoons",
      "appliances,Front loader|Double door refrigerator",
      "mobiles,Smartphone",
      "laptops,Ultrabook",
      "dress for kids,Party dress",
      "pant for men,Blue jeans|Black trousers",
      "phant,Blue jeans|Black trousers"
  })
  void searchesAcrossDepartments(String query, String expected) {
    var products = List.of(
        item("Clear phone case", "Mobile Accessories", "Cases", ""),
        item("Smartphone", "Mobiles", "Android", "Free case"),
        item("Ultrabook", "Laptops", "Gaming", "Includes bag"),
        item("Travel backpack", "Laptop Accessories", "Bags", ""),
        item("Travel bag", "Accessories", "Bags", ""),
        item("Front loader", "Washing Machines", "Automatic", ""),
        item("Double door refrigerator", "Refrigerators", "Double door", ""),
        item("Oak bed", "Furniture", "Beds", "Solid wood"),
        item("Metal bed", "Furniture", "Beds", ""),
        item("Storage jars", "Kitchen Decor", "Containers", ""),
        item("Measuring spoons", "Cooking Accessories", "Tools", ""),
        item("Party dress", "Kids", "Girls Clothing", ""),
        item("Blue jeans", "Men", "Jeans", ""),
        item("Black trousers", "Men", "Trousers", ""));
    for (boolean inventory : List.of(false, true)) {
      assertThat(new ProductSearch(query).ranked(products, inventory))
          .extracting(Product::getName).containsExactlyElementsOf(List.of(expected.split("[|]")));
    }
  }

  @ParameterizedTest
  @CsvSource({
      "phant for men,Black pants|Blue jeans",
      "dress for women,Silk dress",
      "dress for girls,Pink dress",
      "jeans top,Crop top|Red top",
      "shirt for boys,White shirt",
      "BLACK   pant for MEN,Black pants",
      "shoes for women,Black sneakers",
      "toys for kids,Wooden toys",
      "pents for gents,Black pants|Blue jeans",
      "shert for male,Black shirt",
      "jens for men,Blue jeans",
      "dres for ladies,Silk dress",
      "children toys,Wooden toys",
      "female sneakers,Black sneakers"
  })
  void matchesOnlyRequestedProducts(String query, String expected) {
    for (boolean inventory : List.of(true, false)) {
      assertThat(new ProductSearch(query).ranked(catalog,inventory))
          .extracting(Product::getName).containsExactlyElementsOf(List.of(expected.split("[|]")));
    }
  }
}
