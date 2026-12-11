package com.example.epamnequitechnicaltest.franchise.repository;

import com.example.epamnequitechnicaltest.franchise.domain.Branch;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.core.ResolvableType;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit test for the {@link BranchRepository} Spring Data R2DBC interface.
 * There is no database here by design (project convention: repositories are tested
 * without a DB), so a real derived-query execution cannot be exercised. The tests
 * therefore pin the CONTRACT that callers and Spring Data rely on:
 * <ul>
 *   <li>reflection over the declared type hierarchy and its generic parameters, so a
 *       future refactor to a non-reactive repository fails the build;</li>
 *   <li>reflection over the {@code findByFranchiseId} derived query signature, pinning
 *       the {@code Flux<Branch>} return type and the {@code Long} parameter that Spring
 *       Data uses to match the FK-based index {@code idx_branch_franchise_id};</li>
 *   <li>a Mockito mock of the interface whose reactive signals ({@code onNext},
 *       {@code onComplete}, {@code onError}) are asserted with StepVerifier, documenting
 *       the reactive behaviour callers depend on. Note: the mock tests pin the reactive
 *       contract of {@code findByFranchiseId}, not real query behaviour — the generated
 *       implementation is provided by Spring Data at runtime.</li>
 * </ul>
 */
class BranchRepositoryTest {

    private static final Long FRANCHISE_ID = 1L;
    private static final Long BRANCH_ID = 10L;
    private static final String BRANCH_NAME = "Branch A";
    private static final Instant CREATED_AT = Instant.parse("2026-01-15T10:30:00Z");
    private static final Instant UPDATED_AT = Instant.parse("2026-01-16T11:45:00Z");

    private static final Branch FIRST_BRANCH = Branch.builder()
            .id(BRANCH_ID)
            .franchiseId(FRANCHISE_ID)
            .name(BRANCH_NAME)
            .createdAt(CREATED_AT)
            .updatedAt(UPDATED_AT)
            .build();

    private static final Branch SECOND_BRANCH = Branch.builder()
            .id(11L)
            .franchiseId(FRANCHISE_ID)
            .name("Branch B")
            .createdAt(CREATED_AT)
            .updatedAt(UPDATED_AT)
            .build();

    @Nested
    @DisplayName("interface contract")
    class InterfaceContract {

        @Test
        @DisplayName("is a ReactiveCrudRepository parameterized with Branch and Long")
        void shouldBeReactiveCrudRepositoryOfBranchAndLongWhenInspectedByReflection() {
            assertThat(ReactiveCrudRepository.class)
                    .as("BranchRepository must be a ReactiveCrudRepository")
                    .isAssignableFrom(BranchRepository.class);

            ResolvableType repositoryType = ResolvableType.forClass(BranchRepository.class)
                    .as(Repository.class);
            assertThat(repositoryType.getGeneric(0).resolve())
                    .as("Spring Data Repository<T, ID> must be parameterized with the domain type")
                    .isEqualTo(Branch.class);
            assertThat(repositoryType.getGeneric(1).resolve())
                    .as("Spring Data Repository<T, ID> must be parameterized with the id type")
                    .isEqualTo(Long.class);
        }

        @Test
        @DisplayName("findByFranchiseId takes a Long and returns Flux<Branch>")
        void shouldDeclareFindByFranchiseIdWithLongParameterAndFluxOfBranchReturn() throws NoSuchMethodException {
            var method = BranchRepository.class.getMethod("findByFranchiseId", Long.class);

            assertThat(method.getReturnType())
                    .as("findByFranchiseId must return a Flux<Branch>")
                    .isEqualTo(Flux.class);
            assertThat(ResolvableType.forMethodReturnType(method).getGeneric(0).resolve())
                    .as("findByFranchiseId must be typed as Flux<Branch>, not a raw Flux")
                    .isEqualTo(Branch.class);
        }
    }

    @Nested
    @DisplayName("findByFranchiseId reactive contract (Mockito mock)")
    class FindByFranchiseId {

        @Test
        @DisplayName("emits the branches of the franchise and completes")
        void shouldEmitBranchesOfFranchiseAndComplete() {
            BranchRepository repository = mock(BranchRepository.class);
            when(repository.findByFranchiseId(FRANCHISE_ID)).thenReturn(Flux.just(FIRST_BRANCH, SECOND_BRANCH));

            StepVerifier.create(repository.findByFranchiseId(FRANCHISE_ID))
                    .expectNextCount(2)
                    .verifyComplete();

            verify(repository, times(1)).findByFranchiseId(FRANCHISE_ID);
        }

        @Test
        @DisplayName("completes without elements when the franchise has no branches")
        void shouldCompleteWithoutElementsWhenFranchiseHasNoBranches() {
            BranchRepository repository = mock(BranchRepository.class);
            when(repository.findByFranchiseId(FRANCHISE_ID)).thenReturn(Flux.empty());

            StepVerifier.create(repository.findByFranchiseId(FRANCHISE_ID))
                    .verifyComplete();

            verify(repository, times(1)).findByFranchiseId(FRANCHISE_ID);
        }

        @Test
        @DisplayName("propagates the error when the query fails")
        void shouldPropagateErrorWhenQueryFails() {
            BranchRepository repository = mock(BranchRepository.class);
            IllegalStateException dbFailure = new IllegalStateException("db down");
            when(repository.findByFranchiseId(FRANCHISE_ID)).thenReturn(Flux.error(dbFailure));

            StepVerifier.create(repository.findByFranchiseId(FRANCHISE_ID))
                    .expectErrorMatches(error -> error == dbFailure)
                    .verify();

            verify(repository, times(1)).findByFranchiseId(FRANCHISE_ID);
        }
    }
}