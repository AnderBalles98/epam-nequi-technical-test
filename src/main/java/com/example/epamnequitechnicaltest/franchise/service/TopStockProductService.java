package com.example.epamnequitechnicaltest.franchise.service;

import com.example.epamnequitechnicaltest.franchise.dto.TopStockProductResponse;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Use-case contract for the CA #7 report
 * ({@code GET /api/v1/franchises/{franchiseId}/top-stock-products}). Returns
 * {@code Mono} so the caller composes the flow without blocking, per the
 * project reactive conventions.
 */
public interface TopStockProductService {

    /**
     * Returns the top-stock report of CA #7: the product with the highest
     * {@code stock} of every branch of the given franchise. Tie-break rule:
     * when two products of the same branch share the same maximum stock, the
     * one with the LOWEST product id wins (deterministic report). Branches
     * without products produce no row; an empty result is an emitted empty
     * list, never an error.
     *
     * @param franchiseId id of the franchise whose branches' top-stock products are reported
     * @return a {@code Mono} emitting one {@link TopStockProductResponse} per
     *         branch of the franchise that has products
     */
    Mono<List<TopStockProductResponse>> findTopStockProducts(Long franchiseId);
}