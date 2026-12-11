package com.example.epamnequitechnicaltest.franchise.service.impl;

import com.example.epamnequitechnicaltest.franchise.domain.Product;
import com.example.epamnequitechnicaltest.franchise.dto.ProductRenameRequest;
import com.example.epamnequitechnicaltest.franchise.dto.ProductRequest;
import com.example.epamnequitechnicaltest.franchise.dto.ProductResponse;
import com.example.epamnequitechnicaltest.franchise.dto.StockUpdateRequest;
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
class ProductServiceImplTest {

    private static final Long BRANCH_ID = 10L;
    private static final Long FRANCHISE_ID = 7L;
    private static final String PRODUCT_NAME = "Product A";
    private static final Long STOCK = 25L;
    private static final Long PRODUCT_ID = 100L;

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

    @Nested
    @DisplayName("renameProduct")
    class RenameProduct {

        private static final String NEW_NAME = "New";

        @Test
        @DisplayName("renames an existing product and returns the mapped response")
        void shouldRenameProductAndReturnResponseWhenProductExists() {
            Product existingProduct = Product.builder()
                    .id(PRODUCT_ID)
                    .branchId(BRANCH_ID)
                    .name(PRODUCT_NAME)
                    .stock(STOCK)
                    .version(0L)
                    .build();
            Product renamedProduct = Product.builder()
                    .id(PRODUCT_ID)
                    .branchId(BRANCH_ID)
                    .name(NEW_NAME)
                    .stock(STOCK)
                    .version(0L)
                    .build();
            ProductResponse expectedResponse =
                    new ProductResponse(PRODUCT_ID, BRANCH_ID, NEW_NAME, STOCK);

            when(productRepository.findById(PRODUCT_ID)).thenReturn(Mono.just(existingProduct));
            when(productRepository.save(any(Product.class))).thenReturn(Mono.just(renamedProduct));
            when(productMapper.toResponse(renamedProduct)).thenReturn(expectedResponse);

            StepVerifier.create(productService.renameProduct(PRODUCT_ID, new ProductRenameRequest(NEW_NAME)))
                    .expectNext(expectedResponse)
                    .verifyComplete();

            ArgumentCaptor<Product> savedProductCaptor = ArgumentCaptor.forClass(Product.class);
            verify(productRepository, times(1)).findById(PRODUCT_ID);
            verify(productRepository, times(1)).save(savedProductCaptor.capture());
            // The captured entity must carry the NEW name while keeping the original
            // identity/branch/stock/version: this is an UPDATE of the existing row,
            // not a new insert (id and version preserved for optimistic locking),
            // and the stock column must be untouched by a rename.
            assertThat(savedProductCaptor.getValue().getName()).isEqualTo(NEW_NAME);
            assertThat(savedProductCaptor.getValue().getId()).isEqualTo(PRODUCT_ID);
            assertThat(savedProductCaptor.getValue().getBranchId()).isEqualTo(BRANCH_ID);
            assertThat(savedProductCaptor.getValue().getStock()).isEqualTo(STOCK);
            assertThat(savedProductCaptor.getValue().getVersion()).isEqualTo(0L);
        }

        @Test
        @DisplayName("fails with ResourceNotFoundException when the product does not exist")
        void shouldFailWithResourceNotFoundExceptionWhenProductDoesNotExist() {
            when(productRepository.findById(PRODUCT_ID)).thenReturn(Mono.empty());

            StepVerifier.create(productService.renameProduct(PRODUCT_ID, new ProductRenameRequest(NEW_NAME)))
                    .expectErrorSatisfies(error -> assertThat(error)
                            .isInstanceOf(ResourceNotFoundException.class)
                            .hasMessageContaining(String.valueOf(PRODUCT_ID)))
                    .verify();

            verify(productRepository, times(0)).save(any());
        }

        @Test
        @DisplayName("propagates the error when the product lookup fails")
        void shouldPropagateErrorWhenFindByIdFails() {
            when(productRepository.findById(PRODUCT_ID))
                    .thenReturn(Mono.error(new IllegalStateException("db down")));

            StepVerifier.create(productService.renameProduct(PRODUCT_ID, new ProductRenameRequest(NEW_NAME)))
                    .expectError(IllegalStateException.class)
                    .verify();

            verify(productRepository, times(0)).save(any());
        }
    }

    @Nested
    @DisplayName("deleteProduct")
    class DeleteProduct {

        @Test
        @DisplayName("completes without emitting when the product exists")
        void shouldCompleteWithoutEmittingWhenProductExists() {
            when(productRepository.existsById(PRODUCT_ID)).thenReturn(Mono.just(true));
            when(productRepository.deleteById(PRODUCT_ID)).thenReturn(Mono.empty());

            StepVerifier.create(productService.deleteProduct(PRODUCT_ID))
                    .expectNextCount(0)
                    .verifyComplete();

            verify(productRepository, times(1)).existsById(PRODUCT_ID);
            verify(productRepository, times(1)).deleteById(PRODUCT_ID);
        }

        @Test
        @DisplayName("fails with ResourceNotFoundException when the product does not exist")
        void shouldFailWithResourceNotFoundExceptionWhenProductDoesNotExist() {
            when(productRepository.existsById(PRODUCT_ID)).thenReturn(Mono.just(false));

            StepVerifier.create(productService.deleteProduct(PRODUCT_ID))
                    .expectErrorSatisfies(error -> assertThat(error)
                            .isInstanceOf(ResourceNotFoundException.class)
                            .hasMessageContaining(String.valueOf(PRODUCT_ID)))
                    .verify();

            verify(productRepository, times(1)).existsById(PRODUCT_ID);
            verify(productRepository, times(0)).deleteById(any(Long.class));
        }

        @Test
        @DisplayName("propagates the error when the existence check fails")
        void shouldPropagateErrorWhenExistenceCheckFails() {
            when(productRepository.existsById(PRODUCT_ID)).thenReturn(Mono.error(new IllegalStateException("db down")));

            StepVerifier.create(productService.deleteProduct(PRODUCT_ID))
                    .expectError(IllegalStateException.class)
                    .verify();

            verify(productRepository, times(0)).deleteById(any(Long.class));
        }
    }

    @Nested
    @DisplayName("updateStock")
    class UpdateStock {

        private static final Long UPDATED_STOCK = 99L;

        @Test
        @DisplayName("updates the stock of an existing product and returns the mapped response")
        void shouldUpdateStockAndReturnProductWhenProductExists() {
            Product existingProduct = Product.builder()
                    .id(PRODUCT_ID)
                    .branchId(BRANCH_ID)
                    .name(PRODUCT_NAME)
                    .stock(STOCK)
                    .version(0L)
                    .build();
            Product updatedProduct = Product.builder()
                    .id(PRODUCT_ID)
                    .branchId(BRANCH_ID)
                    .name(PRODUCT_NAME)
                    .stock(UPDATED_STOCK)
                    .version(0L)
                    .build();
            ProductResponse expectedResponse =
                    new ProductResponse(PRODUCT_ID, BRANCH_ID, PRODUCT_NAME, UPDATED_STOCK);

            when(productRepository.findById(PRODUCT_ID)).thenReturn(Mono.just(existingProduct));
            when(productRepository.save(any(Product.class))).thenReturn(Mono.just(updatedProduct));
            when(productMapper.toResponse(updatedProduct)).thenReturn(expectedResponse);

            StepVerifier.create(productService.updateStock(PRODUCT_ID, new StockUpdateRequest(UPDATED_STOCK)))
                    .expectNext(expectedResponse)
                    .verifyComplete();

            ArgumentCaptor<Product> savedProductCaptor = ArgumentCaptor.forClass(Product.class);
            verify(productRepository, times(1)).findById(PRODUCT_ID);
            verify(productRepository, times(1)).save(savedProductCaptor.capture());
            // The captured entity must carry the NEW stock while keeping the original
            // identity/branch/name/version: this is an UPDATE of the existing row,
            // not a new insert (id and version preserved for optimistic locking).
            assertThat(savedProductCaptor.getValue().getStock()).isEqualTo(UPDATED_STOCK);
            assertThat(savedProductCaptor.getValue().getId()).isEqualTo(PRODUCT_ID);
            assertThat(savedProductCaptor.getValue().getBranchId()).isEqualTo(BRANCH_ID);
            assertThat(savedProductCaptor.getValue().getName()).isEqualTo(PRODUCT_NAME);
            assertThat(savedProductCaptor.getValue().getVersion()).isEqualTo(0L);
        }

        @Test
        @DisplayName("fails with IllegalArgumentException when the requested stock is negative")
        void shouldFailWithIllegalArgumentExceptionWhenStockIsNegative() {
            StepVerifier.create(productService.updateStock(PRODUCT_ID, new StockUpdateRequest(-1L)))
                    .expectError(IllegalArgumentException.class)
                    .verify();

            verify(productRepository, times(0)).findById(any(Long.class));
            verify(productRepository, times(0)).save(any());
        }

        @Test
        @DisplayName("fails with ResourceNotFoundException when the product does not exist")
        void shouldFailWithResourceNotFoundExceptionWhenProductDoesNotExist() {
            when(productRepository.findById(PRODUCT_ID)).thenReturn(Mono.empty());

            StepVerifier.create(productService.updateStock(PRODUCT_ID, new StockUpdateRequest(UPDATED_STOCK)))
                    .expectErrorSatisfies(error -> assertThat(error)
                            .isInstanceOf(ResourceNotFoundException.class)
                            .hasMessageContaining(String.valueOf(PRODUCT_ID)))
                    .verify();

            verify(productRepository, times(0)).save(any());
        }

        @Test
        @DisplayName("propagates the error when the product lookup fails")
        void shouldPropagateErrorWhenFindByIdFails() {
            when(productRepository.findById(PRODUCT_ID))
                    .thenReturn(Mono.error(new IllegalStateException("db down")));

            StepVerifier.create(productService.updateStock(PRODUCT_ID, new StockUpdateRequest(UPDATED_STOCK)))
                    .expectError(IllegalStateException.class)
                    .verify();

            verify(productRepository, times(0)).save(any());
        }
    }

    @Nested
    @DisplayName("findProducts")
    class FindProducts {

        private Product firstProduct;
        private Product secondProduct;
        private Product thirdProduct;
        private ProductResponse firstResponse;
        private ProductResponse secondResponse;
        private ProductResponse thirdResponse;

        @BeforeEach
        void setUpProducts() {
            firstProduct = Product.builder().id(1L).branchId(BRANCH_ID).name("Product A").stock(STOCK).build();
            secondProduct = Product.builder().id(2L).branchId(BRANCH_ID).name("Product B").stock(STOCK).build();
            thirdProduct = Product.builder().id(3L).branchId(BRANCH_ID + 1).name("Product C").stock(STOCK).build();
            firstResponse = new ProductResponse(1L, BRANCH_ID, "Product A", STOCK);
            secondResponse = new ProductResponse(2L, BRANCH_ID, "Product B", STOCK);
            thirdResponse = new ProductResponse(3L, BRANCH_ID + 1, "Product C", STOCK);
        }

        @Test
        @DisplayName("uses the AND intersection query when both branchId and franchiseId are provided")
        void shouldUseIntersectionQueryWhenBothFiltersAreProvided() {
            when(productRepository.findByBranchIdAndFranchiseId(BRANCH_ID, FRANCHISE_ID))
                    .thenReturn(Flux.just(firstProduct, secondProduct));
            when(productMapper.toResponse(firstProduct)).thenReturn(firstResponse);
            when(productMapper.toResponse(secondProduct)).thenReturn(secondResponse);

            StepVerifier.create(productService.getProducts(BRANCH_ID, FRANCHISE_ID))
                    .expectNext(List.of(firstResponse, secondResponse))
                    .verifyComplete();

            verify(productRepository, times(1)).findByBranchIdAndFranchiseId(BRANCH_ID, FRANCHISE_ID);
            verify(productRepository, times(0)).findByBranchId(any());
            verify(productRepository, times(0)).findByFranchiseId(any());
            verify(productRepository, times(0)).findAll();
        }

        @Test
        @DisplayName("filters by branch only when just branchId is provided")
        void shouldUseFindByBranchIdWhenOnlyBranchIdIsProvided() {
            when(productRepository.findByBranchId(BRANCH_ID))
                    .thenReturn(Flux.just(firstProduct, secondProduct));
            when(productMapper.toResponse(firstProduct)).thenReturn(firstResponse);
            when(productMapper.toResponse(secondProduct)).thenReturn(secondResponse);

            StepVerifier.create(productService.getProducts(BRANCH_ID, null))
                    .expectNext(List.of(firstResponse, secondResponse))
                    .verifyComplete();

            verify(productRepository, times(1)).findByBranchId(BRANCH_ID);
            verify(productRepository, times(0)).findByBranchIdAndFranchiseId(any(), any());
            verify(productRepository, times(0)).findByFranchiseId(any());
            verify(productRepository, times(0)).findAll();
        }

        @Test
        @DisplayName("filters by franchise only when just franchiseId is provided")
        void shouldUseFindByFranchiseIdWhenOnlyFranchiseIdIsProvided() {
            when(productRepository.findByFranchiseId(FRANCHISE_ID))
                    .thenReturn(Flux.just(firstProduct, secondProduct, thirdProduct));
            when(productMapper.toResponse(firstProduct)).thenReturn(firstResponse);
            when(productMapper.toResponse(secondProduct)).thenReturn(secondResponse);
            when(productMapper.toResponse(thirdProduct)).thenReturn(thirdResponse);

            StepVerifier.create(productService.getProducts(null, FRANCHISE_ID))
                    .expectNext(List.of(firstResponse, secondResponse, thirdResponse))
                    .verifyComplete();

            verify(productRepository, times(1)).findByFranchiseId(FRANCHISE_ID);
            verify(productRepository, times(0)).findByBranchIdAndFranchiseId(any(), any());
            verify(productRepository, times(0)).findByBranchId(any());
            verify(productRepository, times(0)).findAll();
        }

        @Test
        @DisplayName("returns all products when neither filter is provided")
        void shouldUseFindAllWhenNeitherFilterIsProvided() {
            when(productRepository.findAll())
                    .thenReturn(Flux.just(firstProduct, secondProduct, thirdProduct));
            when(productMapper.toResponse(firstProduct)).thenReturn(firstResponse);
            when(productMapper.toResponse(secondProduct)).thenReturn(secondResponse);
            when(productMapper.toResponse(thirdProduct)).thenReturn(thirdResponse);

            StepVerifier.create(productService.getProducts(null, null))
                    .expectNext(List.of(firstResponse, secondResponse, thirdResponse))
                    .verifyComplete();

            verify(productRepository, times(1)).findAll();
            verify(productRepository, times(0)).findByBranchIdAndFranchiseId(any(), any());
            verify(productRepository, times(0)).findByBranchId(any());
            verify(productRepository, times(0)).findByFranchiseId(any());
        }

        @Test
        @DisplayName("emits an empty list when the intersection query has no matches")
        void shouldReturnEmptyListWhenIntersectionQueryIsEmpty() {
            when(productRepository.findByBranchIdAndFranchiseId(BRANCH_ID, FRANCHISE_ID))
                    .thenReturn(Flux.empty());

            StepVerifier.create(productService.getProducts(BRANCH_ID, FRANCHISE_ID))
                    .expectNext(List.of())
                    .verifyComplete();

            verify(productRepository, times(1)).findByBranchIdAndFranchiseId(BRANCH_ID, FRANCHISE_ID);
            verify(productRepository, times(0)).findByBranchId(any());
            verify(productRepository, times(0)).findByFranchiseId(any());
            verify(productRepository, times(0)).findAll();
        }

        @Test
        @DisplayName("emits an empty list when the branch query has no matches")
        void shouldReturnEmptyListWhenBranchQueryIsEmpty() {
            when(productRepository.findByBranchId(BRANCH_ID)).thenReturn(Flux.empty());

            StepVerifier.create(productService.getProducts(BRANCH_ID, null))
                    .expectNext(List.of())
                    .verifyComplete();

            verify(productRepository, times(1)).findByBranchId(BRANCH_ID);
            verify(productRepository, times(0)).findByBranchIdAndFranchiseId(any(), any());
            verify(productRepository, times(0)).findByFranchiseId(any());
            verify(productRepository, times(0)).findAll();
        }

        @Test
        @DisplayName("emits an empty list when the franchise query has no matches")
        void shouldReturnEmptyListWhenFranchiseQueryIsEmpty() {
            when(productRepository.findByFranchiseId(FRANCHISE_ID)).thenReturn(Flux.empty());

            StepVerifier.create(productService.getProducts(null, FRANCHISE_ID))
                    .expectNext(List.of())
                    .verifyComplete();

            verify(productRepository, times(1)).findByFranchiseId(FRANCHISE_ID);
            verify(productRepository, times(0)).findByBranchIdAndFranchiseId(any(), any());
            verify(productRepository, times(0)).findByBranchId(any());
            verify(productRepository, times(0)).findAll();
        }

        @Test
        @DisplayName("emits an empty list when the unfiltered query has no matches")
        void shouldReturnEmptyListWhenUnfilteredQueryIsEmpty() {
            when(productRepository.findAll()).thenReturn(Flux.empty());

            StepVerifier.create(productService.getProducts(null, null))
                    .expectNext(List.of())
                    .verifyComplete();

            verify(productRepository, times(1)).findAll();
            verify(productRepository, times(0)).findByBranchIdAndFranchiseId(any(), any());
            verify(productRepository, times(0)).findByBranchId(any());
            verify(productRepository, times(0)).findByFranchiseId(any());
        }

        @Test
        @DisplayName("propagates the error when the intersection or franchise query fails")
        void shouldPropagateErrorWhenIntersectionOrFranchiseQueryFails() {
            when(productRepository.findByBranchIdAndFranchiseId(BRANCH_ID, FRANCHISE_ID))
                    .thenReturn(Flux.error(new IllegalStateException("db down")));
            when(productRepository.findByFranchiseId(FRANCHISE_ID))
                    .thenReturn(Flux.error(new IllegalStateException("db down")));

            StepVerifier.create(productService.getProducts(BRANCH_ID, FRANCHISE_ID))
                    .expectError(IllegalStateException.class)
                    .verify();

            StepVerifier.create(productService.getProducts(null, FRANCHISE_ID))
                    .expectError(IllegalStateException.class)
                    .verify();

            verify(productRepository, times(1)).findByBranchIdAndFranchiseId(BRANCH_ID, FRANCHISE_ID);
            verify(productRepository, times(1)).findByFranchiseId(FRANCHISE_ID);
        }

        @Test
        @DisplayName("propagates the error when the branch or unfiltered query fails")
        void shouldPropagateErrorWhenBranchOrUnfilteredQueryFails() {
            when(productRepository.findByBranchId(BRANCH_ID))
                    .thenReturn(Flux.error(new IllegalStateException("db down")));
            when(productRepository.findAll())
                    .thenReturn(Flux.error(new IllegalStateException("db down")));

            StepVerifier.create(productService.getProducts(BRANCH_ID, null))
                    .expectError(IllegalStateException.class)
                    .verify();

            StepVerifier.create(productService.getProducts(null, null))
                    .expectError(IllegalStateException.class)
                    .verify();

            verify(productRepository, times(1)).findByBranchId(BRANCH_ID);
            verify(productRepository, times(1)).findAll();
        }
    }
}