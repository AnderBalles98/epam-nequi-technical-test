package com.example.epamnequitechnicaltest.franchise.mapper;

import com.example.epamnequitechnicaltest.franchise.domain.Branch;
import com.example.epamnequitechnicaltest.franchise.dto.BranchRequest;
import com.example.epamnequitechnicaltest.franchise.dto.BranchResponse;
import org.springframework.stereotype.Component;

/**
 * Pure entity &lt;-&gt; DTO mapper for the branch aggregate within the franchise
 * bounded context. It is a {@code @Component} (not a static utility) so that a future
 * mapping dependency (e.g. a clock for timestamps) can be injected without changing
 * call sites, mirroring {@link FranchiseMapper}.
 * The methods are synchronous by design: mapping is a pure in-memory transformation
 * with no I/O and no blocking, so wrapping it in {@code Mono} would only add
 * scheduling noise without any reactive contract to preserve.
 */
@Component
public class BranchMapper {

    /**
     * Maps the persisted entity to its API response.
     *
     * @param branch the entity to map, may be null
     * @return the response, or null when the entity is null (callers use the null to
     *         signal "not found" rather than mapping to a fabricated response)
     */
    public BranchResponse toResponse(Branch branch) {
        if (branch == null) {
            return null;
        }
        return new BranchResponse(branch.getId(), branch.getFranchiseId(), branch.getName());
    }

    /**
     * Maps a creation request to a new entity. The id is left null so the database
     * identity column generates it, and the timestamp columns are left to the schema
     * defaults (CURRENT_TIMESTAMP) until auditing is introduced in a later subtask.
     * <p>
     * {@code franchiseId} is a separate parameter rather than being read from the
     * request here so that the mapper stays independent of how the identifier was
     * transported; the controller supplies it from {@code request.franchiseId()} of
     * {@code POST /api/v1/branches} (user decision: the branch resource is not
     * nested under the franchise path).
     *
     * @param franchiseId the owning franchise identifier carried by the request body
     * @param request     the incoming payload, never null (validated upstream)
     * @return the entity ready to be saved
     */
    public Branch toEntity(Long franchiseId, BranchRequest request) {
        return Branch.builder()
                .franchiseId(franchiseId)
                .name(request.name())
                .build();
    }
}