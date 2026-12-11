package com.example.epamnequitechnicaltest.franchise.repository;

import com.example.epamnequitechnicaltest.franchise.domain.Product;
import com.example.epamnequitechnicaltest.franchise.dto.TopStockProductResponse;
import org.springframework.data.r2dbc.repository.Query;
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

    /**
     * Returns all products belonging to the given franchise, i.e. the products of
     * every branch whose {@code branch.franchise_id} equals {@code franchiseId}.
     * <p>
     * Spring Data cannot derive a JOIN from a method name (its keyword grammar has
     * no way to express "via the {@code branch} table"), so the query is explicit
     * via {@link Query}. The {@code :named} placeholders are resolved as SpEL
     * variables from the reflective parameter names, which is reliable because the
     * project compiles with {@code -parameters} (Spring Boot Maven plugin default).
     * <p>
     * The JOIN rides the FK indexes {@code idx_product_branch_id} and
     * {@code idx_branch_franchise_id}. The SQL is plain ANSI (no vendor-specific
     * syntax), so it runs unchanged on both PostgreSQL (production) and H2 (tests).
     *
     * @param franchiseId id of the franchise whose products are looked up
     * @return a {@code Flux} emitting the products of all branches of the franchise
     */
    @Query("""
            SELECT p.* FROM product p
            JOIN branch b ON b.id = p.branch_id
            WHERE b.franchise_id = :franchiseId
            """)
    Flux<Product> findByFranchiseId(Long franchiseId);

    /**
     * Returns the products of the given branch that also belong to the given
     * franchise, completing empty when the branch does not belong to it.
     * <p>
     * This is the AND intersection between the {@code branchId} and
     * {@code franchiseId} filters requested by the product decision for
     * {@code GET /api/v1/products}: only products of {@code branchId} that the
     * franchise also owns are emitted. Like {@link #findByFranchiseId(Long)}, the
     * JOIN cannot be derived from the method name, so the query is explicit via
     * {@link Query} with the same {@code :named} placeholder binding.
     *
     * @param branchId    id of the branch whose products are looked up
     * @param franchiseId id of the franchise the branch must belong to
     * @return a {@code Flux} emitting the branch's products that belong to the franchise,
     *         empty when the branch does not belong to it
     */
    @Query("""
            SELECT p.* FROM product p
            JOIN branch b ON b.id = p.branch_id
            WHERE p.branch_id = :branchId AND b.franchise_id = :franchiseId
            """)
    Flux<Product> findByBranchIdAndFranchiseId(Long branchId, Long franchiseId);

    /**
     * Returns the CA #7 report: the product with the highest {@code stock} of every
     * branch of the given franchise, projected directly into
     * {@link TopStockProductResponse} (including the owning branch id and name).
     * Branches without products produce no row.
     * <p>
     * Tie-break: when two products of the same branch share the same maximum stock,
     * the one with the LOWEST product id wins, so the report is deterministic.
     * <p>
     * The per-branch maximum is computed with the window function
     * {@code ROW_NUMBER() OVER (PARTITION BY p.branch_id ORDER BY p.stock DESC, p.id ASC)}
     * inside a derived table: it scans each branch's products once, expresses the
     * "highest stock, lowest id as tie-break" rule in a single ORDER BY, and is
     * standard SQL supported identically by PostgreSQL 16 and H2 2.5.x (the
     * alternatives — a correlated {@code NOT EXISTS} or GROUP BY + self-join — are
     * either more convoluted or would need the tie-break re-derived).
     * <p>
     * The {@code snake_case} column aliases ({@code branch_id}, {@code branch_name},
     * {@code product_id}, {@code product_name}, {@code stock}) match the record
     * components of {@link TopStockProductResponse} after the default
     * {@code NamingStrategy} snake-to-camel conversion, so Spring Data R2DBC
     * materialises the DTO through the record's canonical constructor
     * ({@code MappingR2dbcConverter} -> {@code MappingRelationalConverter.readAggregate}
     * -> {@code ReflectionEntityInstantiator} with the {@code PreferredConstructor}
     * discovered for the record).
     *
     * @param franchiseId id of the franchise whose branches' top-stock products are reported
     * @return a {@code Flux} emitting one row per branch of the franchise that has products
     */
    @Query("""
            SELECT ranked.branch_id, ranked.branch_name,
                   ranked.product_id, ranked.product_name, ranked.stock
            FROM (
                SELECT b.id AS branch_id, b.name AS branch_name,
                       p.id AS product_id, p.name AS product_name, p.stock AS stock,
                       ROW_NUMBER() OVER (PARTITION BY p.branch_id ORDER BY p.stock DESC, p.id ASC) AS rn
                FROM product p
                JOIN branch b ON b.id = p.branch_id
                WHERE b.franchise_id = :franchiseId
            ) ranked
            WHERE ranked.rn = 1
            """)
    Flux<TopStockProductResponse> findTopStockProductPerBranch(Long franchiseId);
}