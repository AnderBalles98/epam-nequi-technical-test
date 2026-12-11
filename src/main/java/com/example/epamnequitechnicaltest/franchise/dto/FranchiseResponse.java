package com.example.epamnequitechnicaltest.franchise.dto;

/**
 * Outgoing franchise representation exposed by the API: only the persisted identity
 * fields, no timestamps (the technical test contract covers id and name).
 */
public record FranchiseResponse(Long id, String name) {
}