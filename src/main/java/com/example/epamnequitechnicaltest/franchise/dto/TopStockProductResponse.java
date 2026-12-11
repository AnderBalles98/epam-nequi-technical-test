package com.example.epamnequitechnicaltest.franchise.dto;

/**
 * One row of the "top stock products" report of CA #7
 * ({@code GET /api/v1/franchises/{franchiseId}/top-stock-products}): the
 * product with the highest stock of a branch, together with the owning
 * branch id and branch name explicitly requested by the product owner.
 * <p>
 * This is a read-only projection materialised directly by the repository
 * query (Spring Data R2DBC resolves it through the record's canonical
 * constructor whose component names match the SQL column aliases); it is
 * not an API-level DTO assembled by a mapper.
 *
 * @param branchId    id of the branch owning the product
 * @param branchName  name of the branch owning the product
 * @param productId   id of the top-stock product of the branch
 * @param productName name of the top-stock product of the branch
 * @param stock       stock of the top-stock product of the branch
 */
public record TopStockProductResponse(
        Long branchId,
        String branchName,
        Long productId,
        String productName,
        Long stock) {
}