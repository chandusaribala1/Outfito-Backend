package com.outfito.backend.service;

import com.outfito.backend.dto.*;
import com.outfito.backend.entity.*;
import com.outfito.backend.exception.BadRequestException;
import com.outfito.backend.exception.ResourceNotFoundException;
import com.outfito.backend.repository.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class VendorService {
  private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Kolkata");
  private final UserRepository users;
  private final ProductRepository products;
  private final OrderRepository orders;
  private final CartItemRepository cartItems;
  private final ProductImageStorageService images;
  private final StockNotificationService stockNotifications;
  private final ReturnRepository returns;
  private final ReplacementRepository replacements;

  @Transactional(readOnly = true)
  public UserResponse status(String email) {
    return UserResponse.from(findVendor(email));
  }

  @Transactional(readOnly = true)
  public VendorDashboardResponse dashboard(String email) {
    User vendor = approvedVendor(email);
    return new VendorDashboardResponse(
        products.countByVendor_Id(vendor.getId()),
        orders.countVendorOrders(vendor.getId()),
        orders.sumVendorPaidSales(vendor.getId()));
  }

  @Transactional(readOnly = true)
  public VendorReportResponse report(String email, LocalDate date) {
    User vendor = approvedVendor(email);
    Instant start = date.atStartOfDay(BUSINESS_ZONE).toInstant();
    Instant end = date.plusDays(1).atStartOfDay(BUSINESS_ZONE).toInstant();
    return new VendorReportResponse(
        date,
        orders.countVendorOrdersBetween(vendor.getId(), start, end),
        orders.sumVendorPaidSalesBetween(vendor.getId(), start, end));
  }

  @Transactional(readOnly = true)
  public List<VendorProductResponse> products(String email) {
    return products(email, "");
  }

  @Transactional(readOnly = true)
  public List<VendorProductResponse> products(String email, String search) {
    return products(email, search, "");
  }

  @Transactional(readOnly = true)
  public List<VendorProductResponse> products(String email, String search, String category) {
    User vendor = approvedVendor(email);
    var owned = category.isBlank()
        ? products.findByVendor_IdOrderByCreatedAtDesc(vendor.getId())
        : products.findByVendor_IdAndCategoryIgnoreCaseOrderByCreatedAtDesc(vendor.getId(), category);
    return new ProductSearch(search).ranked(owned, true).stream()
        .map(VendorProductResponse::from)
        .toList();
  }

  @Transactional
  public VendorProductResponse createProduct(String email, VendorProductRequest request) {
    User vendor = approvedVendor(email);
    ensureProductIdAvailable(request.id());
    return saveProduct(vendor, request, request.image());
  }

  @Transactional
  public VendorProductResponse createProduct(
      String email, VendorProductRequest request, MultipartFile image) {
    User vendor = approvedVendor(email);
    ensureProductIdAvailable(request.id());
    String imageUrl = images.store(image);
    return saveProduct(vendor, request, imageUrl);
  }

  private void ensureProductIdAvailable(String id) {
    if (products.existsById(id))
      throw new BadRequestException("A product with this id already exists.");
  }

  private VendorProductResponse saveProduct(
      User vendor, VendorProductRequest request, String imageUrl) {
    Product product =
        new Product(
            request.id(),
            request.name(),
            request.brand(),
            request.category(),
            request.subcategory(),
            request.description(),
            request.price(),
            request.salePrice(),
            BigDecimal.ZERO,
            request.sizes(),
            imageUrl,
            false,
            false,
            request.stockQuantity());
    product.setVendor(vendor);
    product.setDeliveryDays(request.deliveryDays());
    return VendorProductResponse.from(products.save(product));
  }

  @Transactional
  public VendorProductResponse updateProduct(
      String email, String id, VendorProductRequest request) {
    User vendor = approvedVendor(email);
    Product current =
        products
            .findByIdAndVendor_IdForUpdate(id, vendor.getId())
            .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
    int oldStock = current.getStockQuantity();
    VendorProductResponse updated = updateProduct(current, request);
    if (request.stockQuantity() > oldStock && stockNotifications != null)
      stockNotifications.publishIfAvailable(current);
    return updated;
  }

  @Transactional
  public VendorProductResponse updateProduct(
      String email, String id, VendorProductRequest request, MultipartFile image) {
    User vendor = approvedVendor(email);
    Product current =
        products
            .findByIdAndVendor_IdForUpdate(id, vendor.getId())
            .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
    int oldStock = current.getStockQuantity();
    String imageUrl = image == null || image.isEmpty() ? request.image() : images.store(image);
    VendorProductResponse updated = updateProduct(current, withImage(request, imageUrl));
    if (request.stockQuantity() > oldStock && stockNotifications != null)
      stockNotifications.publishIfAvailable(current);
    return updated;
  }

  private VendorProductResponse updateProduct(Product current, VendorProductRequest request) {
    String id = current.getId();
    Product replacement =
        new Product(
            id,
            request.name(),
            request.brand(),
            request.category(),
            request.subcategory(),
            request.description(),
            request.price(),
            request.salePrice(),
            current.getRating(),
            request.sizes(),
            request.image(),
            current.isNewArrival(),
            current.isFeatured(),
            request.stockQuantity());
    current.update(replacement);
    current.setDeliveryDays(request.deliveryDays());
    return VendorProductResponse.from(current);
  }

  private VendorProductRequest withImage(VendorProductRequest request, String imageUrl) {
    return new VendorProductRequest(
        request.id(),
        request.name(),
        request.brand(),
        request.category(),
        request.subcategory(),
        request.description(),
        request.price(),
        request.salePrice(),
        request.sizes(),
        imageUrl,
        request.stockQuantity(),
        request.deliveryDays());
  }

  @Transactional
  public void deleteProduct(String email, String id) {
    User vendor = approvedVendor(email);
    Product product =
        products
            .findByIdAndVendor_Id(id, vendor.getId())
            .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
    cartItems.deleteAllByProduct_Id(id);
    if (products.deleteOwnedProduct(product.getId(), vendor.getId()) != 1)
      throw new ResourceNotFoundException("Product not found.");
  }

  @Transactional(readOnly = true)
  public org.springframework.data.domain.Page<VendorOrderResponse> orders(
      String email, Pageable pageable) {
    return orders(email, pageable, "");
  }

  @Transactional(readOnly = true)
  public org.springframework.data.domain.Page<VendorOrderResponse> orders(
      String email, Pageable pageable, String search) {
    User vendor = approvedVendor(email);
    Pageable sortedPageable = PageRequest.of(
        pageable.getPageNumber(),
        pageable.getPageSize(),
        Sort.by(
            Sort.Order.desc("createdAt"),
            Sort.Order.desc("id")
        )
    );
    String term = search.strip().replaceFirst("^#(?=[0-9])", "");
    var page = term.isEmpty() ? orders.findVendorOrders(vendor.getId(), sortedPageable)
        : orders.searchVendor(vendor.getId(), term, sortedPageable);
    List<VendorOrderResponse> responses = vendorOrderResponses(page.getContent(), vendor.getId());
    return new org.springframework.data.domain.PageImpl<>(
        responses, sortedPageable, page.getTotalElements());
  }

  @Transactional
  public VendorOrderResponse updateTracking(
      String email, Long orderId, Long itemId, String requestedStatus) {
    User vendor = approvedVendor(email);
    OrderEntity order =
        orders
            .findById(orderId)
            .orElseThrow(() -> new ResourceNotFoundException("Order not found."));
    OrderItemEntity item =
        order.getItems().stream()
            .filter(row -> row.getId().equals(itemId) && belongsTo(row, vendor.getId()))
            .findFirst()
            .orElseThrow(() -> new ResourceNotFoundException("Order item not found."));
    OrderItemEntity.TrackingStatus next;
    try {
      next = OrderItemEntity.TrackingStatus.valueOf(requestedStatus);
    } catch (IllegalArgumentException ex) {
      throw new BadRequestException("Invalid tracking status.");
    }
    boolean allowed =
        item.getTrackingStatus() == OrderItemEntity.TrackingStatus.CONFIRMED
                && next == OrderItemEntity.TrackingStatus.SHIPPED
            || item.getTrackingStatus() == OrderItemEntity.TrackingStatus.SHIPPED
                && next == OrderItemEntity.TrackingStatus.DELIVERED;
    if (!allowed)
      throw new BadRequestException(
          "Tracking can only move from confirmed to shipped to delivered.");
    item.setTrackingStatus(next);
    if (next == OrderItemEntity.TrackingStatus.DELIVERED) item.setDeliveredAt(LocalDate.now(BUSINESS_ZONE));
    order.updateStatusFromItems();
    return vendorOrderResponse(order, vendor.getId());
  }

  @Transactional
  public VendorOrderResponse updateExpectedDelivery(String email, Long orderId, Long itemId,
      LocalDate date) {
    User vendor = approvedVendor(email);
    if (date.isBefore(LocalDate.now(BUSINESS_ZONE)) || date.isAfter(LocalDate.now(BUSINESS_ZONE).plusDays(90)))
      throw new BadRequestException("Expected delivery date must be within the next 90 days.");
    OrderEntity order = orders.findById(orderId)
        .orElseThrow(() -> new ResourceNotFoundException("Order not found."));
    OrderItemEntity item = order.getItems().stream()
        .filter(row -> row.getId().equals(itemId) && belongsTo(row, vendor.getId()))
        .findFirst().orElseThrow(() -> new ResourceNotFoundException("Order item not found."));
    if (item.getTrackingStatus() == OrderItemEntity.TrackingStatus.DELIVERED
        || item.getTrackingStatus() == OrderItemEntity.TrackingStatus.CANCELLED)
      throw new BadRequestException("Delivery date cannot be changed for a completed item.");
    item.setExpectedDeliveryDate(date);
    return vendorOrderResponse(order, vendor.getId());
  }

  private VendorOrderResponse vendorOrderResponse(OrderEntity order, Long vendorId) {
    return vendorOrderResponses(List.of(order), vendorId).getFirst();
  }

  private List<VendorOrderResponse> vendorOrderResponses(List<OrderEntity> source, Long vendorId) {
    var vendorItems = source.stream().flatMap(order -> order.getItems().stream())
        .filter(item -> belongsTo(item, vendorId)).toList();
    var allItemIds = vendorItems.stream().map(OrderItemEntity::getId).toList();
    var productIds = vendorItems.stream().map(OrderItemEntity::getProductId).distinct().toList();
    var returnStatuses = new java.util.HashMap<Long, String>();
    var replacementStatuses = new java.util.HashMap<Long, String>();
    var currentStocks = new java.util.HashMap<String, Integer>();
    if (!allItemIds.isEmpty()) {
      if (returns != null) returns.findAllByItem_IdIn(allItemIds)
          .forEach(request -> returnStatuses.put(request.getItem().getId(), request.getStatus()));
      if (replacements != null) replacements.findAllByItem_IdIn(allItemIds)
          .forEach(request -> replacementStatuses.put(request.getItem().getId(), request.getStatus()));
    }
    if (!productIds.isEmpty()) {
      products.findAllById(productIds)
          .forEach(product -> currentStocks.put(product.getId(), product.getStockQuantity()));
    }
    return source.stream().map(order -> vendorOrderResponse(
        order, vendorId, returnStatuses, replacementStatuses, currentStocks)).toList();
  }

  private VendorOrderResponse vendorOrderResponse(OrderEntity order, Long vendorId,
      java.util.Map<Long, String> returnStatuses, java.util.Map<Long, String> replacementStatuses,
      java.util.Map<String, Integer> currentStocks) {
    var items = order.getItems().stream().filter(item -> belongsTo(item, vendorId)).toList();
    BigDecimal sales = items.stream()
        .map(item -> item.getSalePrice().multiply(BigDecimal.valueOf(item.getQuantity())))
        .reduce(BigDecimal.ZERO, BigDecimal::add);
    var address = order.getAddress();
    return new VendorOrderResponse(order.getId(), order.getCreatedAt(), order.getStatus().name(),
        new AddressRequest(address.fullName(), address.mobile(), address.addressLine(), address.city(), address.state(), address.postalCode()),
        items.stream().map(item -> OrderItemResponse.from(item, returnStatuses.get(item.getId()),
            replacementStatuses.get(item.getId()), currentStocks.get(item.getProductId()))).toList(), sales);
  }

  private boolean belongsTo(OrderItemEntity item, Long vendorId) {
    return item.getVendor() != null && item.getVendor().getId().equals(vendorId);
  }

  User approvedVendor(String email) {
    User vendor = findVendor(email);
    if (!"APPROVED".equals(vendor.getVendorStatus()))
      throw new AccessDeniedException("Vendor approval is required to use the portal.");
    return vendor;
  }

  private User findVendor(String email) {
    User vendor =
        users
            .findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException("Vendor not found."));
    if (vendor.getRole() != User.Role.VENDOR)
      throw new AccessDeniedException("Vendor account required.");
    return vendor;
  }
}
