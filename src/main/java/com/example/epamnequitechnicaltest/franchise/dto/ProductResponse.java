package com.example.epamnequitechnicaltest.franchise.dto;

/**
 * API response for a product. Timestamps and the optimistic-locking version are
 * intentionally excluded: they are persistence concerns the API surface does not
 * expose for this aggregate.
 */
public record ProductResponse(
        Long id,
        Long branchId,
        String name,
        Long stock) {
}