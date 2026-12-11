package com.example.epamnequitechnicaltest.franchise.mapper;

import com.example.epamnequitechnicaltest.franchise.domain.Branch;
import com.example.epamnequitechnicaltest.franchise.dto.BranchRequest;
import com.example.epamnequitechnicaltest.franchise.dto.BranchResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Plain JUnit 5 test (no Spring context, no Mockito) for {@link BranchMapper}.
 * The mapper is a pure, synchronous component: entity &lt;-&gt; DTO mapping has no
 * reactive contract to honour (it performs no I/O and never blocks), so the tests
 * assert plain values without StepVerifier.
 */
class BranchMapperTest {

    private static final Long BRANCH_ID = 10L;
    private static final Long FRANCHISE_ID = 1L;
    private static final String BRANCH_NAME = "Branch A";
    private static final Instant CREATED_AT = Instant.parse("2026-01-15T10:30:00Z");
    private static final Instant UPDATED_AT = Instant.parse("2026-01-16T11:45:00Z");

    private final BranchMapper mapper = new BranchMapper();

    @Nested
    @DisplayName("toResponse")
    class ToResponse {

        @Test
        @DisplayName("maps id, franchiseId and name of the entity to the response")
        void shouldMapEntityToResponseWhenEntityHasData() {
            Branch branch = Branch.builder()
                    .id(BRANCH_ID)
                    .franchiseId(FRANCHISE_ID)
                    .name(BRANCH_NAME)
                    .createdAt(CREATED_AT)
                    .updatedAt(UPDATED_AT)
                    .build();

            BranchResponse response = mapper.toResponse(branch);

            assertThat(response.id()).isEqualTo(BRANCH_ID);
            assertThat(response.franchiseId()).isEqualTo(FRANCHISE_ID);
            assertThat(response.name()).isEqualTo(BRANCH_NAME);
        }
    }

    @Nested
    @DisplayName("toEntity")
    class ToEntity {

        @Test
        @DisplayName("maps franchiseId and request name and leaves id null so the DB identity generates it")
        void shouldMapRequestToEntityWhenFranchiseIdAndRequestAreProvided() {
            BranchRequest request = new BranchRequest(FRANCHISE_ID, BRANCH_NAME);

            Branch branch = mapper.toEntity(FRANCHISE_ID, request);

            assertThat(branch.getFranchiseId()).isEqualTo(FRANCHISE_ID);
            assertThat(branch.getName()).isEqualTo(BRANCH_NAME);
            assertThat(branch.getId()).isNull();
        }
    }
}