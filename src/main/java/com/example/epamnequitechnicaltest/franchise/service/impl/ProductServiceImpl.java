package com.example.epamnequitechnicaltest.franchise.service.impl;

import com.example.epamnequitechnicaltest.franchise.dto.ProductRequest;
import com.example.epamnequitechnicaltest.franchise.dto.ProductResponse;
import com.example.epamnequitechnicaltest.franchise.mapper.ProductMapper;
import com.example.epamnequitechnicaltest.franchise.repository.BranchRepository;
import com.example.epamnequitechnicaltest.franchise.repository.ProductRepository;
import com.example.epamnequitechnicaltest.franchise.service.ProductService;
import com.example.epamnequitechnicaltest.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/**
 * Reactive implementation of {@link ProductService}.
 * <p>
 * The flow is a strictly sequential chain, NOT a {@code Mono.zip} composition: the
 * {@code save} call depends on the outcome of the branch existence check, so the two
 * calls cannot run concurrently. {@code Mono.zip} subscribes to its sources in parallel
 * and would attempt the insert even when the branch does not exist; the sequential
 * {@code flatMap} preserves the "check first, then save" ordering while still never
 * blocking.
 */
@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final BranchRepository branchRepository;

    private final ProductRepository productRepository;

    private final ProductMapper productMapper;

    @Override
    public Mono<ProductResponse> addProduct(ProductRequest request) {
        return branchRepository.existsById(request.branchId())
                .flatMap(branchExists -> {
                    if (!branchExists) {
                        return Mono.error(new ResourceNotFoundException("Branch", request.branchId()));
                    }
                    return productRepository.save(productMapper.toEntity(request))
                            .map(productMapper::toResponse);
                });
    }
}