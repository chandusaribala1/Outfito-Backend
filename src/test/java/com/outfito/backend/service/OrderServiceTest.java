package com.outfito.backend.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.outfito.backend.client.PaymentClient;
import com.outfito.backend.config.AppProperties;
import com.outfito.backend.dto.*;
import com.outfito.backend.entity.*;
import com.outfito.backend.exception.*;
import com.outfito.backend.repository.*;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {
  @Mock OrderRepository orders;
  @Mock CartService cart;
  @Mock UserRepository users;
  @Mock ProductRepository products;
  @Mock PaymentClient payment;
  @Mock StockNotificationService stockNotifications;
  @Mock ReturnRepository returns;
  @Mock ReplacementRepository replacements;
  OrderService service;
  User user;
  Product product;
  CartItemEntity row;
  AppProperties props;

  @BeforeEach
  void setUp() {
    props =
        new AppProperties(
            new AppProperties.Cors("http://localhost:4200"),
            new AppProperties.Shipping(new BigDecimal("1999"), new BigDecimal("99")),
            new AppProperties.Payment("http://localhost:8080", new BigDecimal("100000")),
            new AppProperties.Pincode("https://api.postalpincode.in"),
            new AppProperties.Admin("", ""));
    service = new OrderService(orders, cart, users, products, props, payment,
        stockNotifications, returns, replacements);
    user = new User("Shopper", "shopper@example.com", "9876543210", "hash", User.Role.CUSTOMER);
    product =
        new Product(
            "tee",
            "Tee",
            "Brand",
            "Men",
            "T-shirts",
            "Desc",
            new BigDecimal("2500"),
            new BigDecimal("1800"),
            new BigDecimal("4.0"),
            List.of("M"),
            "/images/tee.jpg",
            false,
            true,
            8);
    row = new CartItemEntity(user, product, "M", 1);
  }

  private PlaceOrderRequest request() {
    return new PlaceOrderRequest(
        new AddressRequest(
            "Shopper", "9876543210", "12 Market Street", "Delhi", "Delhi", "110001"));
  }

  private void happyMocks(List<CartItemEntity> rows) {
    when(users.findByEmail("shopper@example.com")).thenReturn(Optional.of(user));
    when(cart.entities("shopper@example.com")).thenReturn(rows);
    lenient().when(orders.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
    lenient().when(orders.save(any())).thenAnswer(call -> call.getArgument(0));
    rows.forEach(
        row ->
            lenient()
                .when(products.findByIdForUpdate(row.getProduct().getId()))
                .thenReturn(Optional.of(row.getProduct())));
    lenient()
        .when(payment.charge(anyString(), any()))
        .thenReturn(new PaymentResult.Success("txn-1"));
  }

  @Test
  @DisplayName("placeOrder_quantityTwo_reducesSharedStockByTwo")
  void placeOrder_quantityTwo_reducesSharedStockByTwo() {
    product =
        new Product(
            "tee",
            "Tee",
            "Brand",
            "Men",
            "T-shirts",
            "Desc",
            new BigDecimal("2500"),
            new BigDecimal("1800"),
            new BigDecimal("4.0"),
            List.of("M"),
            "/images/tee.jpg",
            false,
            true,
            40);
    row = new CartItemEntity(user, product, "M", 2);
    happyMocks(List.of(row));
    ArgumentCaptor<OrderEntity> captor = ArgumentCaptor.forClass(OrderEntity.class);
    var response = service.placeOrder("shopper@example.com", request());
    verify(orders).save(captor.capture());
    verify(products, never()).delete(any());
    verify(cart).clear("shopper@example.com");
    assertThat(product.getStockQuantity()).isEqualTo(38);
    assertThat(captor.getValue().getItems()).hasSize(1);
    assertThat(response.paymentStatus()).isEqualTo("PAID");
  }

  @Test
  @DisplayName("placeOrder_emptyCart_throwsBadRequest")
  void placeOrder_emptyCart_throwsBadRequest() {
    when(users.findByEmail("shopper@example.com")).thenReturn(Optional.of(user));
    when(cart.entities("shopper@example.com")).thenReturn(List.of());
    assertThatThrownBy(() -> service.placeOrder("shopper@example.com", request()))
        .isInstanceOf(BadRequestException.class)
        .hasMessage("Your bag is empty.");
    verify(orders, never()).save(any());
  }

  @Test
  @DisplayName("placeOrder_insufficientStock_throwsConflictBeforeSave")
  void placeOrder_insufficientStock_throwsConflictBeforeSave() {
    product.reduceStock(8);
    happyMocks(List.of(row));
    assertThatThrownBy(() -> service.placeOrder("shopper@example.com", request()))
        .isInstanceOf(InsufficientStockException.class);
    verify(orders, never()).save(any());
    verify(orders, never()).saveAndFlush(any());
  }

  @ParameterizedTest
  @CsvSource({"1900,99", "1999,0", "2500,0"})
  @DisplayName("placeOrder_subtotal_usesConfiguredShipping")
  void placeOrder_subtotal_usesConfiguredShipping(String sale, String expectedFee) {
    product =
        new Product(
            "tee",
            "Tee",
            "Brand",
            "Men",
            "T-shirts",
            "Desc",
            new BigDecimal("3000"),
            new BigDecimal(sale),
            new BigDecimal("4.0"),
            List.of("M"),
            "/images/tee.jpg",
            false,
            true,
            8);
    row = new CartItemEntity(user, product, "M", 1);
    happyMocks(List.of(row));
    assertThat(service.placeOrder("shopper@example.com", request()).shippingFee())
        .isEqualByComparingTo(expectedFee);
  }

  @Test
  @DisplayName("placeOrder_paymentFailure_throwsAndKeepsCart")
  void placeOrder_paymentFailure_throwsAndKeepsCart() {
    happyMocks(List.of(row));
    when(payment.charge(anyString(), any())).thenReturn(new PaymentResult.Failure("declined"));
    assertThatThrownBy(() -> service.placeOrder("shopper@example.com", request()))
        .isInstanceOf(PaymentFailedException.class);
    verify(cart, never()).clear(anyString());
  }

  @Test
  @DisplayName("cancelOrder_confirmedOrder_restoresStock")
  void cancelOrder_confirmedOrder_restoresStock() {
    product.reduceStock(2);
    var order =
        new OrderEntity(
            user,
            OrderEntity.OrderStatus.CONFIRMED,
            new BigDecimal("100"),
            BigDecimal.ZERO,
            new BigDecimal("100"),
            new OrderEntity.Address(
                "Shopper", "9876543210", "12 Market St", "Delhi", "Delhi", "110001"));
    order.addItem(
        new OrderItemEntity(
            "tee",
            "Tee",
            "Brand",
            "Men",
            "/images/tee.jpg",
            BigDecimal.TEN,
            BigDecimal.ONE,
            "M",
            2));
    when(orders.findByIdForUpdate(7L)).thenReturn(Optional.of(order));
    when(products.findByIdForUpdate("tee")).thenReturn(Optional.of(product));
    assertThat(service.cancelOrder("shopper@example.com", 7L).status()).isEqualTo("Cancelled");
    assertThat(product.getStockQuantity()).isEqualTo(8);
  }

  @Test
  @DisplayName("cancelOrder_cancelledOrder_throwsBadRequest")
  void cancelOrder_cancelledOrder_throwsBadRequest() {
    var order =
        new OrderEntity(
            user,
            OrderEntity.OrderStatus.CANCELLED,
            BigDecimal.ONE,
            BigDecimal.ZERO,
            BigDecimal.ONE,
            new OrderEntity.Address(
                "Shopper", "9876543210", "12 Market St", "Delhi", "Delhi", "110001"));
    when(orders.findByIdForUpdate(7L)).thenReturn(Optional.of(order));
    assertThatThrownBy(() -> service.cancelOrder("shopper@example.com", 7L))
        .isInstanceOf(BadRequestException.class);
  }

  @Test
  @DisplayName("updateStatus_confirmedToShipped_appliesTransition")
  void updateStatus_confirmedToShipped_appliesTransition() {
    var order =
        new OrderEntity(
            user,
            OrderEntity.OrderStatus.CONFIRMED,
            BigDecimal.ONE,
            BigDecimal.ZERO,
            BigDecimal.ONE,
            new OrderEntity.Address(
                "Shopper", "9876543210", "12 Market St", "Delhi", "Delhi", "110001"));
    when(orders.findByIdForUpdate(7L)).thenReturn(Optional.of(order));
    assertThat(service.updateStatus(7L, "SHIPPED").status()).isEqualTo("Shipped");
  }

  @Test
  @DisplayName("updateStatus_confirmedToDelivered_rejectsTransition")
  void updateStatus_confirmedToDelivered_rejectsTransition() {
    var order =
        new OrderEntity(
            user,
            OrderEntity.OrderStatus.CONFIRMED,
            BigDecimal.ONE,
            BigDecimal.ZERO,
            BigDecimal.ONE,
            new OrderEntity.Address(
                "Shopper", "9876543210", "12 Market St", "Delhi", "Delhi", "110001"));
    when(orders.findByIdForUpdate(7L)).thenReturn(Optional.of(order));
    assertThatThrownBy(() -> service.updateStatus(7L, "DELIVERED"))
        .isInstanceOf(BadRequestException.class);
  }

  @Test
  @DisplayName("updateStatus_shippedToDelivered_recordsActualDeliveryDate")
  void updateStatus_shippedToDelivered_recordsActualDeliveryDate() {
    var order =
        new OrderEntity(
            user,
            OrderEntity.OrderStatus.SHIPPED,
            BigDecimal.ONE,
            BigDecimal.ZERO,
            BigDecimal.ONE,
            new OrderEntity.Address(
                "Shopper", "9876543210", "12 Market St", "Delhi", "Delhi", "110001"));
    var item =
        new OrderItemEntity(
            "tee", "Tee", "Brand", "Men", "/images/tee.jpg", BigDecimal.TEN,
            BigDecimal.ONE, "M", 1);
    order.addItem(item);
    order.setStatus(OrderEntity.OrderStatus.SHIPPED);
    when(orders.findByIdForUpdate(7L)).thenReturn(Optional.of(order));

    assertThat(service.updateStatus(7L, "DELIVERED").status()).isEqualTo("Delivered");
    assertThat(item.getDeliveredAt()).isEqualTo(java.time.LocalDate.now(java.time.ZoneId.of("Asia/Kolkata")));
  }
}
