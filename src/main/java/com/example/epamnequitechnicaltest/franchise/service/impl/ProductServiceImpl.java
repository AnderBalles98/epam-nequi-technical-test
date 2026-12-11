package com.example.epamnequitechnicaltest.franchise.service.impl;

import com.example.epamnequitechnicaltest.franchise.domain.Product;
import com.example.epamnequitechnicaltest.franchise.dto.ProductRequest;
import com.example.epamnequitechnicaltest.franchise.dto.ProductResponse;
import com.example.epamnequitechnicaltest.franchise.mapper.ProductMapper;
import com.example.epamnequitechnicaltest.franchise.repository.BranchRepository;
import com.example.epamnequitechnicaltest.franchise.repository.ProductRepository;
import com.example.epamnequitechnicaltest.franchise.service.ProductService;
import com.example.epamnequitechnicaltest.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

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

    @Override
    public Mono<List<ProductResponse>> getProducts(Long branchId, Long franchiseId) {
        return Mono.defer(() -> selectAll(branchId, franchiseId)
                .map(productMapper::toResponse)
                .collectList());
    }

    /**
     * Deletes only after the existence check confirms the product: the delete is
     * dependent on the check, so this is a sequential {@code flatMap} chain and NOT a
     * {@code Mono.zip} composition — {@code zip} subscribes to its sources in parallel
     * and could issue the delete even when the product does not exist. The sequential
     * chain preserves "check first, then delete" while still never blocking.
     */
    @Override
    public Mono<Void> deleteProduct(Long productId) {
        return productRepository.existsById(productId)
                .flatMap(exists -> exists
                        ? productRepository.deleteById(productId)
                        : Mono.error(new ResourceNotFoundException("Product", productId)));
    }

    /**
     * Resolves the single {@link reactor.core.publisher.Flux} of products for the
     * filter decision order documented on {@link ProductService#getProducts}:
     * both filters -> AND intersection; branch only; franchise only; neither -> all.
     */
    private Flux<Product> selectAll(Long branchId, Long franchiseId) {
        if (branchId != null && franchiseId != null) {
            return productRepository.findByBranchIdAndFranchiseId(branchId, franchiseId);
        }
        if (branchId != null) {
            return productRepository.findByBranchId(branchId);
        }
        if (franchiseId != null) {
            return productRepository.findByFranchiseId(franchiseId);
        }
        return productRepository.findAll();
    }
}