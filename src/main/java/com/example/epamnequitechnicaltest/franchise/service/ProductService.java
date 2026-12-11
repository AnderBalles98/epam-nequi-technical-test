package com.example.epamnequitechnicaltest.franchise.service;

import com.example.epamnequitechnicaltest.franchise.dto.ProductRenameRequest;
import com.example.epamnequitechnicaltest.franchise.dto.ProductRequest;
import com.example.epamnequitechnicaltest.franchise.dto.ProductResponse;
import com.example.epamnequitechnicaltest.franchise.dto.StockUpdateRequest;
import reactor.core.publisher.Mono;

import java.util.List;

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

    /**
     * Lists products, optionally filtered by branch and/or franchise. The filter is
     * selected by the following decision order (user decision): when BOTH
     * {@code branchId} and {@code franchiseId} are non-null, the filter is the AND
     * intersection (products of the branch that the franchise also owns); when only
     * {@code branchId} is non-null, only that branch's products; when only
     * {@code franchiseId} is non-null, the products of every branch of the franchise;
     * when both are {@code null}, all products. No pagination by design. An empty
     * result is an emitted empty list, never an error.
     *
     * @param branchId    optional branch identifier; {@code null} means no branch filter
     * @param franchiseId optional franchise identifier; {@code null} means no franchise filter
     * @return a {@code Mono} emitting the list of matching product responses
     */
    Mono<List<ProductResponse>> getProducts(Long branchId, Long franchiseId);

    /**
     * Deletes the product with the given identifier. When no product with that
     * identifier exists, the returned {@code Mono} fails with a
     * {@link com.example.epamnequitechnicaltest.shared.exception.ResourceNotFoundException}
     * (mapped to HTTP 404 upstream). On success the {@code Mono} completes empty,
     * per the project convention for operations without a return value.
     *
     * @param productId identifier of the product to delete
     * @return a {@code Mono} completing empty on successful deletion
     */
    Mono<Void> deleteProduct(Long productId);

    /**
     * Updates the stock of the product with the given identifier to the requested
     * value. Emits the updated product (mapped response, HTTP 200 upstream) on
     * success; fails with
     * {@link com.example.epamnequitechnicaltest.shared.exception.ResourceNotFoundException}
     * (HTTP 404 upstream) when no product with that identifier exists; a negative
     * stock is rejected with {@link IllegalArgumentException} before any repository
     * access. Only the stock column changes; the rest of the row (branch, name,
     * version-guarded by optimistic locking) is preserved.
     *
     * @param productId identifier of the product whose stock is updated
     * @param request   the stock update payload, validated upstream
     * @return a {@code Mono} emitting the response of the updated product
     */
    Mono<ProductResponse> updateStock(Long productId, StockUpdateRequest request);

    /**
     * Renames the product with the given identifier. Uses PUT semantics: the request
     * carries the single mandatory name attribute, so it fully replaces the stored
     * name. Emits the renamed product (mapped response, HTTP 200 upstream) on success;
     * fails with
     * {@link com.example.epamnequitechnicaltest.shared.exception.ResourceNotFoundException}
     * (HTTP 404 upstream) when no product with that identifier exists. Only the name
     * column changes; the stock column (and the rest of the row, version-guarded by
     * optimistic locking) is untouched.
     *
     * @param productId identifier of the product to rename
     * @param request   the rename payload, validated upstream
     * @return a {@code Mono} emitting the response of the renamed product
     */
    Mono<ProductResponse> renameProduct(Long productId, ProductRenameRequest request);
}