package com.outfito.backend.dto;

import java.time.Instant;

public record ItemServiceRequestResponse(Long id, Long orderId, Long itemId, String type,
    String status, Instant createdAt) {}
