package com.example.epamnequitechnicaltest.franchise.repository;

import com.example.epamnequitechnicaltest.franchise.domain.Product;
import com.example.epamnequitechnicaltest.franchise.dto.TopStockProductResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.core.ResolvableType;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit test for the {@link ProductRepository} Spring Data R2DBC interface.
 * There is no database here by design (project convention: repositories are tested
 * without a DB), so a real derived-query execution cannot be exercised. The tests
 * therefore pin the CONTRACT that callers and Spring Data rely on:
 * <ul>
 *   <li>reflection over the declared type hierarchy and its generic parameters, so a
 *       future refactor to a non-reactive repository fails the build;</li>
 *   <li>reflection over the {@code findByBranchId} derived query signature, pinning
 *       the {@code Flux<Product>} return type and the {@code Long} parameter that Spring
 *       Data uses to match the FK-based index {@code idx_product_branch_id};</li>
 *   <li>reflection over the {@code findByFranchiseId} and {@code findByBranchIdAndFranchiseId}
 *       explicit-{@code @Query} signatures (name, raw return type, parameter count and
 *       types) — these methods JOIN {@code product} with {@code branch}, which Spring Data
 *       cannot derive from a method name, including {@code findTopStockProductPerBranch},
 *       whose {@code @Query} returns the {@link TopStockProductResponse} DTO projection of
 *       CA #7 (highest-stock product per branch, with the owning branch id and name);</li>
 *   <li>Mockito mocks of the interface whose reactive signals ({@code onNext},
 *       {@code onComplete}, {@code onError}) are asserted with StepVerifier, documenting
 *       the reactive behaviour callers depend on. Note: the mock tests pin the reactive
 *       contract, not real query behaviour — the generated implementation is provided
 *       by Spring Data at runtime.</li>
 * </ul>
 */
class ProductRepositoryTest {

    private static final Long BRANCH_ID = 10L;
    private static final Long OTHER_BRANCH_ID = 11L;
    private static final Long FRANCHISE_ID = 5L;
    private static final Long PRODUCT_ID = 100L;
    private static final String PRODUCT_NAME = "Product A";
    private static final Instant CREATED_AT = Instant.parse("2026-01-15T10:30:00Z");
    private static final Instant UPDATED_AT = Instant.parse("2026-01-16T11:45:00Z");

    private static final Product FIRST_PRODUCT = Product.builder()
            .id(PRODUCT_ID)
            .branchId(BRANCH_ID)
            .name(PRODUCT_NAME)
            .stock(50L)
            .version(0L)
            .createdAt(CREATED_AT)
            .updatedAt(UPDATED_AT)
            .build();

    private static final Product SECOND_PRODUCT = Product.builder()
            .id(101L)
            .branchId(BRANCH_ID)
            .name("Product B")
            .stock(20L)
            .version(0L)
            .createdAt(CREATED_AT)
            .updatedAt(UPDATED_AT)
            .build();

    private static final TopStockProductResponse TOP_ROW_FIRST = new TopStockProductResponse(
            BRANCH_ID, "Branch A", PRODUCT_ID, PRODUCT_NAME, 50L);

    private static final TopStockProductResponse TOP_ROW_SECOND = new TopStockProductResponse(
            OTHER_BRANCH_ID, "Branch B", 101L, "Product B", 20L);

    @Nested
    @DisplayName("interface contract")
    class InterfaceContract {

        @Test
        @DisplayName("is a ReactiveCrudRepository parameterized with Product and Long")
        void shouldBeReactiveCrudRepositoryOfProductAndLongWhenInspectedByReflection() {
            assertThat(ReactiveCrudRepository.class)
                    .as("ProductRepository must be a ReactiveCrudRepository")
                    .isAssignableFrom(ProductRepository.class);

            ResolvableType repositoryType = ResolvableType.forClass(ProductRepository.class)
                    .as(Repository.class);
            assertThat(repositoryType.getGeneric(0).resolve())
                    .as("Spring Data Repository<T, ID> must be parameterized with the domain type")
                    .isEqualTo(Product.class);
            assertThat(repositoryType.getGeneric(1).resolve())
                    .as("Spring Data Repository<T, ID> must be parameterized with the id type")
                    .isEqualTo(Long.class);
        }

        @Test
        @DisplayName("findByBranchId takes a Long and returns Flux<Product>")
        void shouldDeclareFindByBranchIdWithLongParameterAndFluxOfProductReturn() throws NoSuchMethodException {
            var method = ProductRepository.class.getMethod("findByBranchId", Long.class);

            assertThat(method.getReturnType())
                    .as("findByBranchId must return a Flux<Product>")
                    .isEqualTo(Flux.class);
            assertThat(ResolvableType.forMethodReturnType(method).getGeneric(0).resolve())
                    .as("findByBranchId must be typed as Flux<Product>, not a raw Flux")
                    .isEqualTo(Product.class);
        }

        @Test
        @DisplayName("findById returns Mono<Product> via the inherited CRUD contract")
        void shouldInheritFindByIdReturningMonoOfProduct() {
            // findById is inherited from ReactiveCrudRepository<T, ID>, so it is erased
            // to findById(Object): Mono. The product typing comes from the repository's
            // own Repository<T, ID> generics (pinned in the sibling test), which is what
            // Spring Data uses to materialise Mono<Product> in the proxy.
            Method findById = Arrays.stream(ProductRepository.class.getMethods())
                    .filter(method -> method.getName().equals("findById"))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError(
                            "ProductRepository must inherit findById from ReactiveCrudRepository"));

            assertThat(findById.getReturnType())
                    .as("findById must return a Mono")
                    .isEqualTo(Mono.class);
            assertThat(ResolvableType.forClass(ProductRepository.class)
                    .as(Repository.class)
                    .getGeneric(0)
                    .resolve())
                    .as("the inherited findById must resolve against Repository<Product, Long>, i.e. Mono<Product>")
                    .isEqualTo(Product.class);
        }
    }

    @Nested
    @DisplayName("findByBranchId reactive contract (Mockito mock)")
    class FindByBranchId {

        @Test
        @DisplayName("emits the products of the branch and completes")
        void shouldEmitProductsOfBranchAndComplete() {
            ProductRepository repository = mock(ProductRepository.class);
            when(repository.findByBranchId(BRANCH_ID)).thenReturn(Flux.just(FIRST_PRODUCT, SECOND_PRODUCT));

            StepVerifier.create(repository.findByBranchId(BRANCH_ID))
                    .expectNextCount(2)
                    .verifyComplete();

            verify(repository, times(1)).findByBranchId(BRANCH_ID);
        }

        @Test
        @DisplayName("completes without elements when the branch has no products")
        void shouldCompleteWithoutElementsWhenBranchHasNoProducts() {
            ProductRepository repository = mock(ProductRepository.class);
            when(repository.findByBranchId(BRANCH_ID)).thenReturn(Flux.empty());

            StepVerifier.create(repository.findByBranchId(BRANCH_ID))
                    .verifyComplete();

            verify(repository, times(1)).findByBranchId(BRANCH_ID);
        }

        @Test
        @DisplayName("propagates the error when the query fails")
        void shouldPropagateErrorWhenQueryFails() {
            ProductRepository repository = mock(ProductRepository.class);
            IllegalStateException dbFailure = new IllegalStateException("db down");
            when(repository.findByBranchId(BRANCH_ID)).thenReturn(Flux.error(dbFailure));

            StepVerifier.create(repository.findByBranchId(BRANCH_ID))
                    .expectErrorMatches(error -> error == dbFailure)
                    .verify();

            verify(repository, times(1)).findByBranchId(BRANCH_ID);
        }
    }

    @Nested
    @DisplayName("findByFranchiseId contract and reactive contract (Mockito mock)")
    class FindByFranchiseId {

        @Test
        @DisplayName("findByFranchiseId takes one Long and returns Flux<Product>")
        void shouldDeclareFindByFranchiseIdWithOneLongParameterAndFluxOfProductReturn() throws NoSuchMethodException {
            Method method = ProductRepository.class.getMethod("findByFranchiseId", Long.class);

            assertThat(method.getName())
                    .as("the explicit @Query method must keep the name findByFranchiseId")
                    .isEqualTo("findByFranchiseId");
            assertThat(method.getReturnType())
                    .as("findByFranchiseId must return a raw Flux")
                    .isEqualTo(Flux.class);
            assertThat(method.getParameterCount())
                    .as("findByFranchiseId must take exactly one parameter")
                    .isEqualTo(1);
            assertThat(method.getParameterTypes()[0])
                    .as("findByFranchiseId's parameter must be a Long")
                    .isEqualTo(Long.class);
            assertThat(ResolvableType.forMethodReturnType(method).getGeneric(0).resolve())
                    .as("findByFranchiseId must be typed as Flux<Product>, not a raw Flux")
                    .isEqualTo(Product.class);
        }

        @Test
        @DisplayName("emits the products of the franchise and completes")
        void shouldEmitProductsOfFranchiseAndComplete() {
            ProductRepository repository = mock(ProductRepository.class);
            when(repository.findByFranchiseId(FRANCHISE_ID)).thenReturn(Flux.just(FIRST_PRODUCT, SECOND_PRODUCT));

            StepVerifier.create(repository.findByFranchiseId(FRANCHISE_ID))
                    .expectNextCount(2)
                    .verifyComplete();

            verify(repository, times(1)).findByFranchiseId(FRANCHISE_ID);
        }

        @Test
        @DisplayName("completes without elements when the franchise has no products")
        void shouldCompleteWithoutElementsWhenFranchiseHasNoProducts() {
            ProductRepository repository = mock(ProductRepository.class);
            when(repository.findByFranchiseId(FRANCHISE_ID)).thenReturn(Flux.empty());

            StepVerifier.create(repository.findByFranchiseId(FRANCHISE_ID))
                    .verifyComplete();

            verify(repository, times(1)).findByFranchiseId(FRANCHISE_ID);
        }

        @Test
        @DisplayName("propagates the error when the query fails")
        void shouldPropagateErrorWhenQueryFails() {
            ProductRepository repository = mock(ProductRepository.class);
            IllegalStateException dbFailure = new IllegalStateException("db down");
            when(repository.findByFranchiseId(FRANCHISE_ID)).thenReturn(Flux.error(dbFailure));

            StepVerifier.create(repository.findByFranchiseId(FRANCHISE_ID))
                    .expectErrorMatches(error -> error == dbFailure)
                    .verify();

            verify(repository, times(1)).findByFranchiseId(FRANCHISE_ID);
        }
    }

    @Nested
    @DisplayName("findByBranchIdAndFranchiseId contract and reactive contract (Mockito mock)")
    class FindByBranchIdAndFranchiseId {

        @Test
        @DisplayName("findByBranchIdAndFranchiseId takes two Longs and returns Flux<Product>")
        void shouldDeclareFindByBranchIdAndFranchiseIdWithTwoLongParametersAndFluxOfProductReturn() throws NoSuchMethodException {
            Method method = ProductRepository.class.getMethod("findByBranchIdAndFranchiseId", Long.class, Long.class);

            assertThat(method.getName())
                    .as("the explicit @Query method must keep the name findByBranchIdAndFranchiseId")
                    .isEqualTo("findByBranchIdAndFranchiseId");
            assertThat(method.getReturnType())
                    .as("findByBranchIdAndFranchiseId must return a raw Flux")
                    .isEqualTo(Flux.class);
            assertThat(method.getParameterCount())
                    .as("findByBranchIdAndFranchiseId must take exactly two parameters")
                    .isEqualTo(2);
            assertThat(method.getParameterTypes())
                    .as("findByBranchIdAndFranchiseId's parameters must be (Long, Long)")
                    .containsExactly(Long.class, Long.class);
            assertThat(ResolvableType.forMethodReturnType(method).getGeneric(0).resolve())
                    .as("findByBranchIdAndFranchiseId must be typed as Flux<Product>, not a raw Flux")
                    .isEqualTo(Product.class);
        }

        @Test
        @DisplayName("emits only the products of the branch that belongs to the franchise")
        void shouldEmitIntersectionProductsAndComplete() {
            ProductRepository repository = mock(ProductRepository.class);
            when(repository.findByBranchIdAndFranchiseId(BRANCH_ID, FRANCHISE_ID))
                    .thenReturn(Flux.just(FIRST_PRODUCT, SECOND_PRODUCT));

            StepVerifier.create(repository.findByBranchIdAndFranchiseId(BRANCH_ID, FRANCHISE_ID))
                    .expectNextCount(2)
                    .verifyComplete();

            verify(repository, times(1)).findByBranchIdAndFranchiseId(BRANCH_ID, FRANCHISE_ID);
        }

        @Test
        @DisplayName("completes without elements when the branch does not belong to the franchise")
        void shouldCompleteWithoutElementsWhenBranchDoesNotBelongToFranchise() {
            ProductRepository repository = mock(ProductRepository.class);
            when(repository.findByBranchIdAndFranchiseId(OTHER_BRANCH_ID, FRANCHISE_ID)).thenReturn(Flux.empty());

            StepVerifier.create(repository.findByBranchIdAndFranchiseId(OTHER_BRANCH_ID, FRANCHISE_ID))
                    .verifyComplete();

            verify(repository, times(1)).findByBranchIdAndFranchiseId(OTHER_BRANCH_ID, FRANCHISE_ID);
        }

        @Test
        @DisplayName("propagates the error when the query fails")
        void shouldPropagateErrorWhenQueryFails() {
            ProductRepository repository = mock(ProductRepository.class);
            IllegalStateException dbFailure = new IllegalStateException("db down");
            when(repository.findByBranchIdAndFranchiseId(BRANCH_ID, FRANCHISE_ID))
                    .thenReturn(Flux.error(dbFailure));

            StepVerifier.create(repository.findByBranchIdAndFranchiseId(BRANCH_ID, FRANCHISE_ID))
                    .expectErrorMatches(error -> error == dbFailure)
                    .verify();

            verify(repository, times(1)).findByBranchIdAndFranchiseId(BRANCH_ID, FRANCHISE_ID);
        }
    }

    @Nested
    @DisplayName("findTopStockProductPerBranch contract and reactive contract (Mockito mock)")
    class FindTopStockProductPerBranch {

        @Test
        @DisplayName("findTopStockProductPerBranch takes one Long and returns Flux<TopStockProductResponse>")
        void shouldDeclareFindTopStockProductPerBranchWithOneLongParameterAndFluxOfDtoReturn() throws NoSuchMethodException {
            Method method = ProductRepository.class.getMethod("findTopStockProductPerBranch", Long.class);

            assertThat(method.getName())
                    .as("the explicit @Query method must keep the name findTopStockProductPerBranch")
                    .isEqualTo("findTopStockProductPerBranch");
            assertThat(method.getReturnType())
                    .as("findTopStockProductPerBranch must return a raw Flux")
                    .isEqualTo(Flux.class);
            assertThat(method.getParameterCount())
                    .as("findTopStockProductPerBranch must take exactly one parameter")
                    .isEqualTo(1);
            assertThat(method.getParameterTypes())
                    .as("findTopStockProductPerBranch's parameter must be a Long")
                    .containsExactly(Long.class);
            assertThat(ResolvableType.forMethodReturnType(method).getGeneric(0).resolve())
                    .as("findTopStockProductPerBranch must be typed as Flux<TopStockProductResponse>, not a raw Flux")
                    .isEqualTo(TopStockProductResponse.class);
        }

        @Test
        @DisplayName("emits one row per branch of the franchise and completes")
        void shouldEmitTopStockRowPerBranchAndComplete() {
            ProductRepository repository = mock(ProductRepository.class);
            when(repository.findTopStockProductPerBranch(FRANCHISE_ID))
                    .thenReturn(Flux.just(TOP_ROW_FIRST, TOP_ROW_SECOND));

            StepVerifier.create(repository.findTopStockProductPerBranch(FRANCHISE_ID))
                    .expectNextCount(2)
                    .verifyComplete();

            verify(repository, times(1)).findTopStockProductPerBranch(FRANCHISE_ID);
        }

        @Test
        @DisplayName("completes without elements when the franchise has no branches with products")
        void shouldCompleteWithoutElementsWhenFranchiseHasNoBranchesWithProducts() {
            ProductRepository repository = mock(ProductRepository.class);
            when(repository.findTopStockProductPerBranch(FRANCHISE_ID)).thenReturn(Flux.empty());

            StepVerifier.create(repository.findTopStockProductPerBranch(FRANCHISE_ID))
                    .verifyComplete();

            verify(repository, times(1)).findTopStockProductPerBranch(FRANCHISE_ID);
        }

        @Test
        @DisplayName("propagates the error when the query fails")
        void shouldPropagateErrorWhenQueryFails() {
            ProductRepository repository = mock(ProductRepository.class);
            IllegalStateException dbFailure = new IllegalStateException("db down");
            when(repository.findTopStockProductPerBranch(FRANCHISE_ID)).thenReturn(Flux.error(dbFailure));

            StepVerifier.create(repository.findTopStockProductPerBranch(FRANCHISE_ID))
                    .expectErrorMatches(error -> error == dbFailure)
                    .verify();

            verify(repository, times(1)).findTopStockProductPerBranch(FRANCHISE_ID);
        }
    }

    @Nested
    @DisplayName("findById reactive contract (Mockito mock)")
    class FindById {

        @Test
        @DisplayName("emits the product when it exists")
        void shouldEmitProductWhenItExists() {
            ProductRepository repository = mock(ProductRepository.class);
            when(repository.findById(PRODUCT_ID)).thenReturn(Mono.just(FIRST_PRODUCT));

            StepVerifier.create(repository.findById(PRODUCT_ID))
                    .expectNext(FIRST_PRODUCT)
                    .verifyComplete();

            verify(repository, times(1)).findById(PRODUCT_ID);
        }

        @Test
        @DisplayName("completes empty when the product does not exist")
        void shouldCompleteEmptyWhenProductDoesNotExist() {
            ProductRepository repository = mock(ProductRepository.class);
            when(repository.findById(PRODUCT_ID)).thenReturn(Mono.empty());

            StepVerifier.create(repository.findById(PRODUCT_ID))
                    .verifyComplete();

            verify(repository, times(1)).findById(PRODUCT_ID);
        }

        @Test
        @DisplayName("propagates the error when the query fails")
        void shouldPropagateErrorWhenQueryFails() {
            ProductRepository repository = mock(ProductRepository.class);
            IllegalStateException dbFailure = new IllegalStateException("db down");
            when(repository.findById(PRODUCT_ID)).thenReturn(Mono.error(dbFailure));

            StepVerifier.create(repository.findById(PRODUCT_ID))
                    .expectErrorMatches(error -> error == dbFailure)
                    .verify();

            verify(repository, times(1)).findById(PRODUCT_ID);
        }
    }
}