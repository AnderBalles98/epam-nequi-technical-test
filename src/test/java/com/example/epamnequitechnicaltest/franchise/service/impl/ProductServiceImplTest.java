package com.example.epamnequitechnicaltest.franchise.service.impl;

import com.example.epamnequitechnicaltest.franchise.domain.Product;
import com.example.epamnequitechnicaltest.franchise.dto.ProductRequest;
import com.example.epamnequitechnicaltest.franchise.dto.ProductResponse;
import com.example.epamnequitechnicaltest.franchise.mapper.ProductMapper;
import com.example.epamnequitechnicaltest.franchise.repository.BranchRepository;
import com.example.epamnequitechnicaltest.franchise.repository.ProductRepository;
import com.example.epamnequitechnicaltest.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    private static final Long BRANCH_ID = 10L;
    private static final String PRODUCT_NAME = "Product A";
    private static final Long STOCK = 25L;

    @Mock
    private BranchRepository branchRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProductMapper productMapper;

    @InjectMocks
    private ProductServiceImpl productService;

    private ProductRequest request;

    @BeforeEach
    void setUp() {
        request = new ProductRequest(BRANCH_ID, PRODUCT_NAME, STOCK);
    }

    @Nested
    @DisplayName("addProduct")
    class AddProduct {

        @Test
        @DisplayName("saves the product and returns the mapped response when the branch exists")
        void shouldReturnCreatedProductWhenBranchExists() {
            Product entityToSave = Product.builder()
                    .branchId(BRANCH_ID)
                    .name(PRODUCT_NAME)
                    .stock(STOCK)
                    .build();
            Product savedProduct = Product.builder()
                    .id(100L)
                    .branchId(BRANCH_ID)
                    .name(PRODUCT_NAME)
                    .stock(STOCK)
                    .build();
            ProductResponse expectedResponse = new ProductResponse(100L, BRANCH_ID, PRODUCT_NAME, STOCK);

            when(branchRepository.existsById(BRANCH_ID)).thenReturn(Mono.just(true));
            when(productMapper.toEntity(request)).thenReturn(entityToSave);
            when(productRepository.save(entityToSave)).thenReturn(Mono.just(savedProduct));
            when(productMapper.toResponse(savedProduct)).thenReturn(expectedResponse);

            StepVerifier.create(productService.addProduct(request))
                    .expectNext(expectedResponse)
                    .verifyComplete();

            verify(branchRepository, times(1)).existsById(BRANCH_ID);
            ArgumentCaptor<Product> savedProductCaptor = ArgumentCaptor.forClass(Product.class);
            verify(productRepository, times(1)).save(savedProductCaptor.capture());
            assertThat(savedProductCaptor.getValue().getBranchId()).isEqualTo(BRANCH_ID);
            assertThat(savedProductCaptor.getValue().getName()).isEqualTo(PRODUCT_NAME);
            assertThat(savedProductCaptor.getValue().getStock()).isEqualTo(STOCK);
            assertThat(savedProductCaptor.getValue().getId()).isNull();
            assertThat(savedProductCaptor.getValue().getVersion()).isNull();
        }

        @Test
        @DisplayName("fails with ResourceNotFoundException when the branch does not exist")
        void shouldFailWithResourceNotFoundExceptionWhenBranchDoesNotExist() {
            when(branchRepository.existsById(BRANCH_ID)).thenReturn(Mono.just(false));

            StepVerifier.create(productService.addProduct(request))
                    .expectErrorSatisfies(error -> assertThat(error)
                            .isInstanceOf(ResourceNotFoundException.class)
                            .hasMessageContaining(String.valueOf(BRANCH_ID)))
                    .verify();

            verify(productRepository, times(0)).save(any());
            verify(branchRepository, times(1)).existsById(BRANCH_ID);
        }

        @Test
        @DisplayName("propagates the error when the branch lookup fails")
        void shouldPropagateErrorWhenBranchLookupFails() {
            when(branchRepository.existsById(BRANCH_ID)).thenReturn(Mono.error(new IllegalStateException("db down")));

            StepVerifier.create(productService.addProduct(request))
                    .expectError(IllegalStateException.class)
                    .verify();

            verify(productRepository, times(0)).save(any());
        }
    }
}