package com.example.epamnequitechnicaltest.franchise.dto;

/**
 * Outgoing branch representation exposed by the API: only the persisted identity
 * fields, no timestamps (the technical test contract covers id, franchiseId and name).
 */
public record BranchResponse(Long id, Long franchiseId, String name) {
}