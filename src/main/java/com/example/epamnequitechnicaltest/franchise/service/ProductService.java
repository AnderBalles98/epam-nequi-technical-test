package com.example.epamnequitechnicaltest.franchise.service;

import com.example.epamnequitechnicaltest.franchise.dto.ProductRequest;
import com.example.epamnequitechnicaltest.franchise.dto.ProductResponse;
import reactor.core.publisher.Mono;

/**
 * Use-case contract for the product bounded context. Returns {@code Mono} so the
 * caller composes the flow without blocking, per the project reactive conventions.
 */
public interface ProductService {

    /**
     * Adds a product under an existing branch. Only the branch identifier is
     * required: the branch already determines the franchise through its FK, so
     * no franchiseId travels here (user decision).
     *
     * @param request the creation payload, validated upstream
     * @return a {@code Mono} emitting the response of the persisted product
     */
    Mono<ProductResponse> addProduct(ProductRequest request);
}