package com.example.epamnequitechnicaltest.franchise.mapper;

import com.example.epamnequitechnicaltest.franchise.domain.Franchise;
import com.example.epamnequitechnicaltest.franchise.dto.FranchiseRequest;
import com.example.epamnequitechnicaltest.franchise.dto.FranchiseResponse;
import org.springframework.stereotype.Component;

/**
 * Pure entity &lt;-&gt; DTO mapper for the franchise bounded context.
 * It is a {@code @Component} (not a static utility) so that a future mapping dependency
 * (e.g. a clock for timestamps) can be injected without changing call sites, and so the
 * service layer depends on an interface-like collaborator per the project conventions.
 * The methods are synchronous by design: mapping is a pure in-memory transformation with
 * no I/O and no blocking, so wrapping it in {@code Mono} would only add scheduling noise
 * without any reactive contract to preserve.
 */
@Component
public class FranchiseMapper {

    /**
     * Maps the persisted entity to its API response.
     *
     * @param franchise the entity to map, may be null
     * @return the response, or null when the entity is null (callers use the null to
     *         signal "not found" rather than mapping to a fabricated response)
     */
    public FranchiseResponse toResponse(Franchise franchise) {
        if (franchise == null) {
            return null;
        }
        return new FranchiseResponse(franchise.getId(), franchise.getName());
    }

    /**
     * Maps a creation request to a new entity. The id is left null so the database
     * identity column generates it, and the timestamp columns are left to the schema
     * defaults (CURRENT_TIMESTAMP) until auditing is introduced in a later subtask.
     *
     * @param request the incoming payload, never null (validated upstream)
     * @return the entity ready to be saved
     */
    public Franchise toEntity(FranchiseRequest request) {
        return Franchise.builder()
                .name(request.name())
                .build();
    }
}