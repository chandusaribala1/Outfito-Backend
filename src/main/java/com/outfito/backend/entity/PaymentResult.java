package com.outfito.backend.entity;

// LEARNING NOTE: A sealed type limits a payment answer to the success and failure records below.
public sealed interface PaymentResult permits PaymentResult.Success, PaymentResult.Failure {
  record Success(String transactionId) implements PaymentResult {}

  record Failure(String message) implements PaymentResult {}
}
