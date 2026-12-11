package com.example.epamnequitechnicaltest.franchise.repository;

import com.example.epamnequitechnicaltest.franchise.domain.Product;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import reactor.core.publisher.Flux;

/**
 * Spring Data R2DBC repository for the {@link Product} entity.
 * <p>
 * Name uniqueness within a branch is deliberately NOT enforced: it was removed by
 * product decision, so the same product name may appear more than once under one
 * branch. The foreign key {@code product.branch_id -> branch.id} guarantees
 * instead that every product belongs to exactly one branch.
 * <p>
 * The non-negativity of {@code stock} is not checked here: it is enforced by the
 * {@code stock >= 0} CHECK constraint on the {@code product} table.
 * <p>
 * {@code R2dbcRepository} is the idiomatic base for Spring Data R2DBC stores: it
 * extends {@code ReactiveCrudRepository} (so CRUD and the caller-visible reactive
 * contract stay the same) and additionally provides {@code ReactiveSortingRepository}
 * and {@code ReactiveQueryByExampleExecutor} support in {@code SimpleR2dbcRepository}.
 */
public interface ProductRepository extends R2dbcRepository<Product, Long> {

    /**
     * Returns all products of the given branch as a {@link Flux}, completing
     * empty when the branch has no products. Backed by the FK index
     * {@code idx_product_branch_id} on {@code product.branch_id}.
     *
     * @param branchId id of the branch whose products are looked up
     * @return a {@code Flux} emitting the products of the branch
     */
    Flux<Product> findByBranchId(Long branchId);
}