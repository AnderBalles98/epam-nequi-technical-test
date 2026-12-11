package com.example.epamnequitechnicaltest.franchise.repository;

import com.example.epamnequitechnicaltest.franchise.domain.Branch;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import reactor.core.publisher.Flux;

/**
 * Spring Data R2DBC repository for the {@link Branch} entity.
 * <p>
 * Name uniqueness within a franchise is deliberately NOT enforced: it was removed by
 * product decision, so the same branch name may appear more than once under one
 * franchise. The foreign key {@code branch.franchise_id -> franchise.id} guarantees
 * instead that every branch belongs to exactly one franchise.
 * <p>
 * {@code R2dbcRepository} is the idiomatic base for Spring Data R2DBC stores: it
 * extends {@code ReactiveCrudRepository} (so CRUD and the caller-visible reactive
 * contract stay the same) and additionally provides {@code ReactiveSortingRepository}
 * and {@code ReactiveQueryByExampleExecutor} support in {@code SimpleR2dbcRepository}.
 */
public interface BranchRepository extends R2dbcRepository<Branch, Long> {

    /**
     * Returns all branches of the given franchise as a {@link Flux}, completing
     * empty when the franchise has no branches. Backed by the FK index
     * {@code idx_branch_franchise_id} on {@code branch.franchise_id}.
     *
     * @param franchiseId id of the franchise whose branches are looked up
     * @return a {@code Flux} emitting the branches of the franchise
     */
    Flux<Branch> findByFranchiseId(Long franchiseId);
}