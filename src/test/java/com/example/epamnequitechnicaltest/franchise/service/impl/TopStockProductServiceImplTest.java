package com.example.epamnequitechnicaltest.franchise.service.impl;

import com.example.epamnequitechnicaltest.franchise.dto.TopStockProductResponse;
import com.example.epamnequitechnicaltest.franchise.repository.FranchiseRepository;
import com.example.epamnequitechnicaltest.franchise.repository.ProductRepository;
import com.example.epamnequitechnicaltest.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TopStockProductServiceImplTest {

    private static final Long FRANCHISE_ID = 42L;

    @Mock
    private FranchiseRepository franchiseRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private TopStockProductServiceImpl topStockProductService;

    @Nested
    @DisplayName("findTopStockProducts")
    class FindTopStockProducts {

        @Test
        @DisplayName("returns one top-stock product per branch when the franchise has branches")
        void shouldReturnOneTopStockProductPerBranchWhenFranchiseHasBranches() {
            TopStockProductResponse row1 =
                    new TopStockProductResponse(1L, "Branch A", 10L, "Product A1", 100L);
            TopStockProductResponse row2 =
                    new TopStockProductResponse(2L, "Branch B", 20L, "Product B1", 50L);

            when(franchiseRepository.existsById(FRANCHISE_ID)).thenReturn(Mono.just(true));
            when(productRepository.findTopStockProductPerBranch(FRANCHISE_ID))
                    .thenReturn(Flux.just(row1, row2));

            StepVerifier.create(topStockProductService.findTopStockProducts(FRANCHISE_ID))
                    .assertNext(rows -> {
                        assertThat(rows).hasSize(2);
                        assertThat(rows).containsExactly(row1, row2);
                        assertThat(rows.get(0).branchId()).isEqualTo(1L);
                        assertThat(rows.get(0).branchName()).isEqualTo("Branch A");
                        assertThat(rows.get(0).productId()).isEqualTo(10L);
                        assertThat(rows.get(0).productName()).isEqualTo("Product A1");
                        assertThat(rows.get(0).stock()).isEqualTo(100L);
                        assertThat(rows.get(1).branchId()).isEqualTo(2L);
                        assertThat(rows.get(1).branchName()).isEqualTo("Branch B");
                        assertThat(rows.get(1).productId()).isEqualTo(20L);
                        assertThat(rows.get(1).productName()).isEqualTo("Product B1");
                        assertThat(rows.get(1).stock()).isEqualTo(50L);
                    })
                    .verifyComplete();

            verify(franchiseRepository, times(1)).existsById(FRANCHISE_ID);
            verify(productRepository, times(1)).findTopStockProductPerBranch(FRANCHISE_ID);
        }

        @Test
        @DisplayName("fails with ResourceNotFoundException when the franchise does not exist")
        void shouldFailWithResourceNotFoundExceptionWhenFranchiseDoesNotExist() {
            when(franchiseRepository.existsById(FRANCHISE_ID)).thenReturn(Mono.just(false));

            StepVerifier.create(topStockProductService.findTopStockProducts(FRANCHISE_ID))
                    .expectErrorSatisfies(error -> assertThat(error)
                            .isInstanceOf(ResourceNotFoundException.class)
                            .hasMessageContaining(String.valueOf(FRANCHISE_ID)))
                    .verify();

            verify(productRepository, times(0)).findTopStockProductPerBranch(any());
        }

        @Test
        @DisplayName("returns a single emission of an empty list when the franchise has no products")
        void shouldReturnEmptyListWhenFranchiseHasNoProducts() {
            when(franchiseRepository.existsById(FRANCHISE_ID)).thenReturn(Mono.just(true));
            when(productRepository.findTopStockProductPerBranch(FRANCHISE_ID))
                    .thenReturn(Flux.empty());

            StepVerifier.create(topStockProductService.findTopStockProducts(FRANCHISE_ID))
                    .expectNext(List.of())
                    .verifyComplete();

            verify(franchiseRepository, times(1)).existsById(FRANCHISE_ID);
            verify(productRepository, times(1)).findTopStockProductPerBranch(FRANCHISE_ID);
        }

        @Test
        @DisplayName("propagates the error when the franchise existence check fails")
        void shouldPropagateErrorWhenExistsByIdFails() {
            when(franchiseRepository.existsById(FRANCHISE_ID))
                    .thenReturn(Mono.error(new IllegalStateException("db down")));

            StepVerifier.create(topStockProductService.findTopStockProducts(FRANCHISE_ID))
                    .expectError(IllegalStateException.class)
                    .verify();

            verify(productRepository, times(0)).findTopStockProductPerBranch(any());
        }
    }
}