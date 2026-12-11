package com.example.epamnequitechnicaltest.franchise.controller;

import com.example.epamnequitechnicaltest.franchise.dto.ProductRenameRequest;
import com.example.epamnequitechnicaltest.franchise.dto.ProductRequest;
import com.example.epamnequitechnicaltest.franchise.dto.ProductResponse;
import com.example.epamnequitechnicaltest.franchise.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import com.example.epamnequitechnicaltest.franchise.dto.StockUpdateRequest;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * HTTP adapter for product creation. Only translates requests to the use-case
 * contract; all business logic lives in {@link ProductService}.
 */
@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    /**
     * Adds a product under the branch referenced by {@code branchId} in the
     * request body and responds with 201 Created; the newly created product
     * representation is returned in the response body only (no Location header
     * is emitted, per project convention).
     *
     * @param request the validated creation payload; carries the owning
     *                {@code branchId}, which determines the franchise through
     *                the branch FK
     * @return a {@code Mono} emitting 201 Created with the product representation
     */
    @PostMapping
    public Mono<ResponseEntity<ProductResponse>> addProduct(
            @Valid @RequestBody ProductRequest request) {
        return productService.addProduct(request)
                .map(response -> ResponseEntity
                        .status(HttpStatus.CREATED)
                        .body(response));
    }

    /**
     * Lists products. Both query parameters are optional: when {@code branchId}
     * is present, only products of that branch are returned; when
     * {@code franchiseId} is present, only products of that franchise are
     * returned; when both are present, the filter is the intersection of both
     * (products of that franchise AND that branch); when both are absent, all
     * products are returned. Results are not paginated, and an empty result
     * set is emitted as an empty JSON array with 200 OK.
     *
     * @param branchId    optional filter by owning branch; {@code null}
     *                    means no filtering
     * @param franchiseId optional filter by owning franchise; {@code null}
     *                    means no filtering
     * @return a {@code Mono} emitting the list of product representations
     */
    @GetMapping
    public Mono<List<ProductResponse>> findProducts(
            @RequestParam(required = false) Long branchId,
            @RequestParam(required = false) Long franchiseId) {
        return productService.getProducts(branchId, franchiseId);
    }

    /**
     * Replaces the stock of the existing product identified by
     * {@code productId}. PUT is used because stock is the only, mandatory
     * field of this sub-resource, so the payload always fully replaces it.
     * Responds with 200 OK and the updated product representation; a 400
     * {@code application/problem+json} document is emitted for negative
     * stock, and a 404 when the product does not exist.
     *
     * @param productId identifier of the product whose stock is updated
     * @param request   the validated payload carrying the new stock value
     * @return a {@code Mono} emitting 200 OK with the updated product representation
     */
    @PutMapping("/{productId}/stock")
    public Mono<ProductResponse> updateStock(
            @PathVariable Long productId,
            @Valid @RequestBody StockUpdateRequest request) {
        return productService.updateStock(productId, request);
    }

    /**
     * Replaces the name of the existing product identified by
     * {@code productId}. PUT is used because the name is the only, mandatory
     * field of this operation, so the payload always fully replaces it; the
     * stock is NOT touched here (use
     * {@code PUT /api/v1/products/{productId}/stock} for that). Responds with
     * 200 OK and the updated product representation; a 400
     * {@code application/problem+json} document is emitted for a blank name,
     * and a 404 when the product does not exist.
     *
     * @param productId identifier of the product to rename
     * @param request   the validated payload carrying the new name
     * @return a {@code Mono} emitting 200 OK with the updated product representation
     */
    @PutMapping("/{productId}")
    public Mono<ProductResponse> renameProduct(
            @PathVariable Long productId,
            @Valid @RequestBody ProductRenameRequest request) {
        return productService.renameProduct(productId, request);
    }

    /**
     * Deletes the existing product identified by {@code productId}.
     * Responds with 204 No Content and an empty body on success; when no
     * product with that id exists, a 404 {@code application/problem+json}
     * document is emitted through the global exception handler.
     *
     * @param productId identifier of the product to delete
     * @return a {@code Mono} emitting 204 No Content with an empty body
     */
    @DeleteMapping("/{productId}")
    public Mono<ResponseEntity<Void>> deleteProduct(@PathVariable Long productId) {
        return productService.deleteProduct(productId)
                .thenReturn(ResponseEntity.noContent().build());
    }
}