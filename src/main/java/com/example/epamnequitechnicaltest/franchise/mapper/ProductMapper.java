package com.example.epamnequitechnicaltest.franchise.mapper;

import com.example.epamnequitechnicaltest.franchise.domain.Product;
import com.example.epamnequitechnicaltest.franchise.dto.ProductRequest;
import com.example.epamnequitechnicaltest.franchise.dto.ProductResponse;
import org.springframework.stereotype.Component;

/**
 * Pure entity &lt;-&gt; DTO mapper for the product aggregate within the franchise
 * bounded context. It is a {@code @Component} (not a static utility) so that a future
 * mapping dependency (e.g. a clock for timestamps) can be injected without changing
 * call sites, mirroring {@link BranchMapper}.
 * The methods are synchronous by design: mapping is a pure in-memory transformation
 * with no I/O and no blocking, so wrapping it in {@code Mono} would only add
 * scheduling noise without any reactive contract to preserve.
 */
@Component
public class ProductMapper {

    /**
     * Maps the persisted entity to its API response.
     *
     * @param product the entity to map, may be null
     * @return the response, or null when the entity is null (callers use the null to
     *         signal "not found" rather than mapping to a fabricated response)
     */
    public ProductResponse toResponse(Product product) {
        if (product == null) {
            return null;
        }
        return new ProductResponse(product.getId(), product.getBranchId(), product.getName(), product.getStock());
    }

    /**
     * Maps a creation request to a new entity. The id is left null so the database
     * identity column generates it, and the {@code version} is left null so Spring
     * Data R2DBC optimistic locking initialises it (schema default: 0) on insert.
     * The timestamp columns are left to the schema defaults (CURRENT_TIMESTAMP)
     * until auditing is introduced in a later subtask.
     * <p>
     * Only the branch identifier is carried from the request: the branch determines
     * the franchise through its FK, so no franchiseId is transported here
     * (user decision: creating a product requires only the branch).
     *
     * @param request the incoming payload, never null (validated upstream)
     * @return the entity ready to be saved
     */
    public Product toEntity(ProductRequest request) {
        return Product.builder()
                .branchId(request.branchId())
                .name(request.name())
                .stock(request.stock())
                .build();
    }
}