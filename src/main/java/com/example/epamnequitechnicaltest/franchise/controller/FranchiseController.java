package com.example.epamnequitechnicaltest.franchise.controller;

import com.example.epamnequitechnicaltest.franchise.dto.FranchiseRenameRequest;
import com.example.epamnequitechnicaltest.franchise.dto.FranchiseRequest;
import com.example.epamnequitechnicaltest.franchise.dto.FranchiseResponse;
import com.example.epamnequitechnicaltest.franchise.dto.TopStockProductResponse;
import com.example.epamnequitechnicaltest.franchise.service.FranchiseService;
import com.example.epamnequitechnicaltest.franchise.service.TopStockProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * HTTP adapter for the franchise bounded context. Only translates requests to
 * the use-case contract; all business logic lives in {@link FranchiseService}.
 */
@RestController
@RequestMapping("/api/v1/franchises")
@RequiredArgsConstructor
public class FranchiseController {

    private final FranchiseService franchiseService;

    private final TopStockProductService topStockProductService;

    /**
     * Creates a franchise and responds with 201 Created; the newly created
     * franchise representation is returned in the response body only (the id
     * is in the body, and no Location header is emitted).
     *
     * @param request the validated creation payload
     * @return a {@code Mono} emitting 201 Created with the franchise representation
     */
    @PostMapping
    public Mono<ResponseEntity<FranchiseResponse>> createFranchise(
            @Valid @RequestBody FranchiseRequest request) {
        return franchiseService.createFranchise(request)
                .map(response -> ResponseEntity
                        .status(HttpStatus.CREATED)
                        .body(response));
    }

    /**
     * Lists all registered franchises in a 200 response body.
     *
     * @return a {@code Mono} emitting the list of every franchise representation
     */
    @GetMapping
    public Mono<List<FranchiseResponse>> findAllFranchises() {
        return franchiseService.getAllFranchises();
    }

    /**
     * Replaces the franchise name (PUT semantics; the rename request carries
     * a single mandatory field). Responds with 200 and the updated franchise
     * representation, 400 {@code application/problem+json} when the name is
     * blank, and 404 when the franchise does not exist.
     *
     * @param franchiseId identifier of the franchise to rename
     * @param request     the validated rename payload
     * @return a {@code Mono} emitting the updated franchise representation
     */
    @PutMapping("/{franchiseId}")
    public Mono<FranchiseResponse> renameFranchise(
            @PathVariable Long franchiseId,
            @Valid @RequestBody FranchiseRenameRequest request) {
        return franchiseService.renameFranchise(franchiseId, request);
    }

    /**
     * CA #7 — returns the highest-stock product of every branch of the given
     * franchise. Each row carries the branch id and branch name explicitly,
     * as required by the product owner. A 404
     * {@code application/problem+json} document is emitted when the franchise
     * does not exist; when there is nothing to report, an empty JSON array
     * is emitted with 200 OK.
     *
     * @param franchiseId identifier of the franchise whose branches' top-stock
     *                    products are reported
     * @return a {@code Mono} emitting the list of top-stock product rows,
     *         one per branch with products
     */
    @GetMapping("/{franchiseId}/top-stock-products")
    public Mono<List<TopStockProductResponse>> findTopStockProducts(
            @PathVariable Long franchiseId) {
        return topStockProductService.findTopStockProducts(franchiseId);
    }
}