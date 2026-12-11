package com.example.epamnequitechnicaltest.franchise.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * Incoming payload for creating a product under a branch. Only the branch identifier
 * is required: the branch already determines the franchise through its FK, so no
 * franchiseId travels in the path or the body (user decision). Stock must not be
 * negative, matching the schema {@code CHECK (stock >= 0)} constraint.
 */
public record ProductRequest(
        @NotNull(message = "Branch id must not be null") Long branchId,
        @NotBlank(message = "Product name must not be blank") String name,
        @NotNull(message = "Stock must not be null")
        @PositiveOrZero(message = "Stock must be zero or positive") Long stock) {
}