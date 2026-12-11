package com.example.epamnequitechnicaltest.franchise.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Incoming payload for creating a branch under a franchise. Both the owning
 * franchise identifier and the name are required; the branch resource is mounted
 * at {@code /api/v1/branches}, so the parent franchise travels in the body rather
 * than in a path variable. Name uniqueness is intentionally not enforced
 * (user decision: no UNIQUE constraints in the schema).
 */
public record BranchRequest(
        @NotNull(message = "Franchise id must not be null") Long franchiseId,
        @NotBlank(message = "Branch name must not be blank") String name) {
}