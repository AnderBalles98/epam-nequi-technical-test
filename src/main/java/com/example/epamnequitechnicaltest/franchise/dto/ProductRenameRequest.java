package com.example.epamnequitechnicaltest.franchise.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Incoming payload for renaming a product (PUT semantics). The name is the
 * single mandatory field, so the whole resource attribute is replaced with
 * the supplied value; a blank name is rejected upstream by validation.
 */
public record ProductRenameRequest(
        @NotBlank(message = "Product name must not be blank") String name) {
}