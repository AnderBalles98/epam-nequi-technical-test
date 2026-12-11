package com.example.epamnequitechnicaltest.franchise.controller;

import com.example.epamnequitechnicaltest.franchise.dto.BranchRenameRequest;
import com.example.epamnequitechnicaltest.franchise.dto.BranchRequest;
import com.example.epamnequitechnicaltest.franchise.dto.BranchResponse;
import com.example.epamnequitechnicaltest.franchise.service.BranchService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * HTTP adapter for branch creation. Only translates requests to the use-case
 * contract; all business logic lives in {@link BranchService}.
 */
@RestController
@RequestMapping("/api/v1/branches")
@RequiredArgsConstructor
public class BranchController {

    private final BranchService branchService;

    /**
     * Adds a branch to the owning franchise referenced in the request body and
     * responds with 201 Created; the newly created branch representation is
     * returned in the response body only (the id is in the body, and no
     * Location header is emitted).
     *
     * @param request the validated creation payload; carries the owning
     *                {@code franchiseId} because the resource is not nested
     *                under the franchise path
     * @return a {@code Mono} emitting 201 Created with the branch representation
     */
    @PostMapping
    public Mono<ResponseEntity<BranchResponse>> addBranch(
            @Valid @RequestBody BranchRequest request) {
        return branchService.addBranch(request.franchiseId(), request)
                .map(response -> ResponseEntity
                        .status(HttpStatus.CREATED)
                        .body(response));
    }

    /**
     * Lists branches. The {@code franchiseId} query parameter is optional:
     * when present, only branches of that franchise are returned; when absent,
     * all branches are returned. Results are not paginated, and an empty
     * result set is emitted as an empty JSON array with 200 OK.
     *
     * @param franchiseId optional filter by owning franchise; {@code null}
     *                    means no filtering
     * @return a {@code Mono} emitting the list of branch representations
     */
    @GetMapping
    public Mono<List<BranchResponse>> findBranches(
            @RequestParam(required = false) Long franchiseId) {
        return branchService.getBranches(franchiseId);
    }

    /**
     * Replaces the branch name identified by the path variable (PUT, single
     * mandatory field). Responds with 200 OK and the updated branch
     * representation (no Location header), 400 when the name is blank, and
     * 404 when the branch does not exist.
     *
     * @param branchId the identifier of the branch to rename
     * @param request  the validated rename payload carrying the new name
     * @return a {@code Mono} emitting the updated branch representation
     */
    @PutMapping("/{branchId}")
    public Mono<BranchResponse> renameBranch(
            @PathVariable Long branchId,
            @Valid @RequestBody BranchRenameRequest request) {
        return branchService.renameBranch(branchId, request);
    }
}