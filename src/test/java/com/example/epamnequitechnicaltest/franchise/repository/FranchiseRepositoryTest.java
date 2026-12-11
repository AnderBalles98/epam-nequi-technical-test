package com.example.epamnequitechnicaltest.franchise.repository;

import com.example.epamnequitechnicaltest.franchise.domain.Franchise;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.data.repository.Repository;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import org.springframework.core.ResolvableType;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit test for the {@link FranchiseRepository} Spring Data R2DBC interface.
 * There is no database here by design (project convention: repositories are tested
 * without a DB), so a real derived-query execution cannot be exercised. The tests
 * therefore pin the CONTRACT that callers and Spring Data rely on:
 * <ul>
 *   <li>reflection over the declared type hierarchy and its generic parameters, so a
 *       future refactor to a non-reactive repository fails the build;</li>
 *   <li>a Mockito mock of the interface whose reactive signals ({@code onNext},
 *       {@code onComplete}, {@code onError}) are asserted with StepVerifier, documenting
 *       the reactive behaviour callers depend on. Note: the mock tests pin the reactive
 *       contract of {@code save} (inherited from the CRUD base), not real query
 *       behaviour — the generated implementation is provided by Spring Data at runtime.</li>
 * </ul>
 */
class FranchiseRepositoryTest {

    private static final Long FRANCHISE_ID = 1L;
    private static final String FRANCHISE_NAME = "Franchise A";
    private static final Instant CREATED_AT = Instant.parse("2026-01-15T10:30:00Z");
    private static final Instant UPDATED_AT = Instant.parse("2026-01-16T11:45:00Z");

    private static final Franchise EXISTING_FRANCHISE = Franchise.builder()
            .id(FRANCHISE_ID)
            .name(FRANCHISE_NAME)
            .createdAt(CREATED_AT)
            .updatedAt(UPDATED_AT)
            .build();

    @Nested
    @DisplayName("interface contract")
    class InterfaceContract {

        @Test
        @DisplayName("is a ReactiveCrudRepository parameterized with Franchise and Long")
        void shouldBeReactiveCrudRepositoryOfFranchiseAndLongWhenInspectedByReflection() {
            assertThat(ReactiveCrudRepository.class)
                    .as("FranchiseRepository must be a ReactiveCrudRepository")
                    .isAssignableFrom(FranchiseRepository.class);

            ResolvableType repositoryType = ResolvableType.forClass(FranchiseRepository.class)
                    .as(Repository.class);
            assertThat(repositoryType.getGeneric(0).resolve())
                    .as("Spring Data Repository<T, ID> must be parameterized with the domain type")
                    .isEqualTo(Franchise.class);
            assertThat(repositoryType.getGeneric(1).resolve())
                    .as("Spring Data Repository<T, ID> must be parameterized with the id type")
                    .isEqualTo(Long.class);
        }

    }

    @Nested
    @DisplayName("save reactive contract (Mockito mock)")
    class Save {

        @Test
        @DisplayName("emits the saved franchise and completes")
        void shouldEmitSavedFranchiseAndComplete() {
            FranchiseRepository repository = mock(FranchiseRepository.class);
            when(repository.save(EXISTING_FRANCHISE)).thenReturn(Mono.just(EXISTING_FRANCHISE));

            StepVerifier.create(repository.save(EXISTING_FRANCHISE))
                    .expectNext(EXISTING_FRANCHISE)
                    .verifyComplete();

            verify(repository, times(1)).save(EXISTING_FRANCHISE);
        }

        @Test
        @DisplayName("propagates the error when the save fails")
        void shouldPropagateErrorWhenSaveFails() {
            FranchiseRepository repository = mock(FranchiseRepository.class);
            IllegalStateException dbFailure = new IllegalStateException("db down");
            when(repository.save(EXISTING_FRANCHISE)).thenReturn(Mono.error(dbFailure));

            StepVerifier.create(repository.save(EXISTING_FRANCHISE))
                    .expectErrorMatches(error -> error == dbFailure)
                    .verify();

            verify(repository, times(1)).save(EXISTING_FRANCHISE);
        }
    }
}