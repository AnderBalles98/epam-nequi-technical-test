package com.example.epamnequitechnicaltest.franchise.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Incoming payload for creating a franchise. The name is required and non-blank;
 * uniqueness per franchise name is enforced at the database level.
 */
public record FranchiseRequest(
        @NotBlank(message = "Franchise name must not be blank") String name) {
}