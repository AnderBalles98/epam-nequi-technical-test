package com.example.epamnequitechnicaltest.franchise.controller;

import com.example.epamnequitechnicaltest.franchise.dto.ProductRequest;
import com.example.epamnequitechnicaltest.franchise.dto.ProductResponse;
import com.example.epamnequitechnicaltest.franchise.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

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
}