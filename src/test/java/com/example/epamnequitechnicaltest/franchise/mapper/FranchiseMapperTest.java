package com.example.epamnequitechnicaltest.franchise.mapper;

import com.example.epamnequitechnicaltest.franchise.domain.Franchise;
import com.example.epamnequitechnicaltest.franchise.dto.FranchiseRequest;
import com.example.epamnequitechnicaltest.franchise.dto.FranchiseResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Plain JUnit 5 test (no Spring context, no Mockito) for {@link FranchiseMapper}.
 * The mapper is a pure, synchronous component: entity &lt;-&gt; DTO mapping has no
 * reactive contract to honour (it performs no I/O and never blocks), so the tests
 * assert plain values without StepVerifier.
 */
class FranchiseMapperTest {

    private static final Long FRANCHISE_ID = 1L;
    private static final String FRANCHISE_NAME = "Franchise A";
    private static final Instant CREATED_AT = Instant.parse("2026-01-15T10:30:00Z");
    private static final Instant UPDATED_AT = Instant.parse("2026-01-16T11:45:00Z");

    private final FranchiseMapper mapper = new FranchiseMapper();

    @Nested
    @DisplayName("toResponse")
    class ToResponse {

        @Test
        @DisplayName("maps every field of the entity to the response")
        void shouldMapEveryFieldWhenEntityIsGiven() {
            Franchise franchise = Franchise.builder()
                    .id(FRANCHISE_ID)
                    .name(FRANCHISE_NAME)
                    .createdAt(CREATED_AT)
                    .updatedAt(UPDATED_AT)
                    .build();

            FranchiseResponse response = mapper.toResponse(franchise);

            assertThat(response.id()).isEqualTo(FRANCHISE_ID);
            assertThat(response.name()).isEqualTo(FRANCHISE_NAME);
        }

        @Test
        @DisplayName("returns null when the entity is null so that no response is fabricated")
        void shouldReturnNullWhenEntityIsNull() {
            FranchiseResponse response = mapper.toResponse(null);

            assertThat(response).isNull();
        }
    }

    @Nested
    @DisplayName("toEntity")
    class ToEntity {

        @Test
        @DisplayName("maps the request name and leaves id null so the DB identity generates it")
        void shouldMapNameAndLeaveIdNullWhenRequestIsGiven() {
            FranchiseRequest request = new FranchiseRequest(FRANCHISE_NAME);

            Franchise franchise = mapper.toEntity(request);

            assertThat(franchise.getName()).isEqualTo(FRANCHISE_NAME);
            assertThat(franchise.getId()).isNull();
        }
    }
}