package com.example.epamnequitechnicaltest.franchise.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * Incoming payload for the stock update of a product
 * ({@code PATCH /api/v1/products/{productId}/stock}). Stock must not be negative,
 * matching the schema {@code CHECK (stock >= 0)} constraint; the bean validation
 * here backs the service-level defensive guard with an HTTP 400 upstream.
 */
public record StockUpdateRequest(
        @NotNull(message = "Stock must not be null")
        @PositiveOrZero(message = "Stock must be zero or positive") Long stock) {
}