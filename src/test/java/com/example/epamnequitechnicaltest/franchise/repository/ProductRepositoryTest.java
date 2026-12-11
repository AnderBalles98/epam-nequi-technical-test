package com.example.epamnequitechnicaltest.franchise.repository;

import com.example.epamnequitechnicaltest.franchise.domain.Product;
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
 *   <li>Mockito mocks of the interface whose reactive signals ({@code onNext},
 *       {@code onComplete}, {@code onError}) are asserted with StepVerifier, documenting
 *       the reactive behaviour callers depend on. Note: the mock tests pin the reactive
 *       contract, not real query behaviour — the generated implementation is provided
 *       by Spring Data at runtime.</li>
 * </ul>
 */
class ProductRepositoryTest {

    private static final Long BRANCH_ID = 10L;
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