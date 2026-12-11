package com.example.epamnequitechnicaltest.franchise.service.impl;

import com.example.epamnequitechnicaltest.franchise.dto.TopStockProductResponse;
import com.example.epamnequitechnicaltest.franchise.repository.FranchiseRepository;
import com.example.epamnequitechnicaltest.franchise.repository.ProductRepository;
import com.example.epamnequitechnicaltest.franchise.service.TopStockProductService;
import com.example.epamnequitechnicaltest.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Reactive implementation of {@link TopStockProductService} for the CA #7 report.
 * <p>
 * The flow is a strictly sequential chain, NOT a {@code Mono.zip} composition: the
 * top-stock query depends on the outcome of the existence check, so the two calls
 * cannot run concurrently. {@code Mono.zip} subscribes to its sources eagerly in
 * parallel and would run the (franchise-scoped) top-stock query even when the
 * franchise does not exist, wasting a query and masking the 404; the sequential
 * {@code flatMap} preserves the "check first, then query" ordering while still
 * never blocking.
 */
@Service
@RequiredArgsConstructor
public class TopStockProductServiceImpl implements TopStockProductService {

    private final FranchiseRepository franchiseRepository;

    private final ProductRepository productRepository;

    @Override
    public Mono<List<TopStockProductResponse>> findTopStockProducts(Long franchiseId) {
        return franchiseRepository.existsById(franchiseId)
                .flatMap(franchiseExists -> {
                    if (!franchiseExists) {
                        return Mono.error(new ResourceNotFoundException("Franchise", franchiseId));
                    }
                    return productRepository.findTopStockProductPerBranch(franchiseId).collectList();
                });
    }
}