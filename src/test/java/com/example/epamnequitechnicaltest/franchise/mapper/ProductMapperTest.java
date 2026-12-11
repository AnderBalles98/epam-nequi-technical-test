package com.example.epamnequitechnicaltest.franchise.mapper;

import com.example.epamnequitechnicaltest.franchise.domain.Product;
import com.example.epamnequitechnicaltest.franchise.dto.ProductRequest;
import com.example.epamnequitechnicaltest.franchise.dto.ProductResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Plain JUnit 5 test (no Spring context, no Mockito) for {@link ProductMapper}.
 * The mapper is a pure, synchronous component: entity &lt;-&gt; DTO mapping has no
 * reactive contract to honour (it performs no I/O and never blocks), so the tests
 * assert plain values without StepVerifier, mirroring {@link BranchMapperTest}.
 */
class ProductMapperTest {

    private static final Long PRODUCT_ID = 100L;
    private static final Long BRANCH_ID = 10L;
    private static final String PRODUCT_NAME = "Product A";
    private static final Long STOCK = 25L;
    private static final Long VERSION = 3L;
    private static final Instant CREATED_AT = Instant.parse("2026-01-15T10:30:00Z");
    private static final Instant UPDATED_AT = Instant.parse("2026-01-16T11:45:00Z");

    private final ProductMapper mapper = new ProductMapper();

    @Nested
    @DisplayName("toResponse")
    class ToResponse {

        @Test
        @DisplayName("maps id, branchId, name and stock of the entity to the response")
        void shouldMapEntityToResponseWhenEntityHasData() {
            // Timestamps and version are intentionally NOT part of the response
            // contract: they are persistence concerns (auditing/optimistic locking)
            // that the API surface does not expose for this aggregate.
            Product product = Product.builder()
                    .id(PRODUCT_ID)
                    .branchId(BRANCH_ID)
                    .name(PRODUCT_NAME)
                    .stock(STOCK)
                    .version(VERSION)
                    .createdAt(CREATED_AT)
                    .updatedAt(UPDATED_AT)
                    .build();

            ProductResponse response = mapper.toResponse(product);

            assertThat(response.id()).isEqualTo(PRODUCT_ID);
            assertThat(response.branchId()).isEqualTo(BRANCH_ID);
            assertThat(response.name()).isEqualTo(PRODUCT_NAME);
            assertThat(response.stock()).isEqualTo(STOCK);
        }
    }

    @Nested
    @DisplayName("toEntity")
    class ToEntity {

        @Test
        @DisplayName("maps branchId, name and stock from the request and leaves id and version null")
        void shouldMapRequestToEntityWhenRequestIsValid() {
            // The request carries ONLY branchId: the branch already determines the
            // franchise through its FK (user decision: no franchiseId in path or body).
            // version is also left null so R2DBC optimistic locking initialises it and
            // the DB defaults (stock >= 0 check, version = 0) apply on insert.
            ProductRequest request = new ProductRequest(BRANCH_ID, PRODUCT_NAME, STOCK);

            Product product = mapper.toEntity(request);

            assertThat(product.getBranchId()).isEqualTo(BRANCH_ID);
            assertThat(product.getName()).isEqualTo(PRODUCT_NAME);
            assertThat(product.getStock()).isEqualTo(STOCK);
            assertThat(product.getId()).isNull();
            assertThat(product.getVersion()).isNull();
        }
    }
}