package com.example.epamnequitechnicaltest.franchise.repository;

import com.example.epamnequitechnicaltest.franchise.domain.Franchise;
import org.springframework.data.r2dbc.repository.R2dbcRepository;

/**
 * Spring Data R2DBC repository for the {@link Franchise} entity.
 * <p>
 * Name uniqueness is deliberately NOT enforced: the technical test does not
 * require it, so duplicate names are allowed by design. Franchises are
 * identified and updated only by their {@code id}; no name-based lookup
 * exists.
 * <p>
 * {@code R2dbcRepository} is the idiomatic base for Spring Data R2DBC stores: it
 * extends {@code ReactiveCrudRepository} (so CRUD and the caller-visible reactive
 * contract stay the same) and additionally provides {@code ReactiveSortingRepository}
 * and {@code ReactiveQueryByExampleExecutor} support in {@code SimpleR2dbcRepository}.
 */
public interface FranchiseRepository extends R2dbcRepository<Franchise, Long> {
}