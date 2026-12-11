package com.example.epamnequitechnicaltest.franchise.service;

import com.example.epamnequitechnicaltest.franchise.dto.BranchRenameRequest;
import com.example.epamnequitechnicaltest.franchise.dto.BranchRequest;
import com.example.epamnequitechnicaltest.franchise.dto.BranchResponse;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Use-case contract for the branch bounded context. Returns {@code Mono} so the
 * caller composes the flow without blocking, per the project reactive conventions.
 */
public interface BranchService {

    /**
     * Adds a branch under an existing franchise.
     *
     * @param franchiseId the owning franchise identifier taken from the request path
     * @param request     the creation payload, validated upstream
     * @return a {@code Mono} emitting the response of the persisted branch
     */
    Mono<BranchResponse> addBranch(Long franchiseId, BranchRequest request);

    /**
     * Lists branches, optionally filtered by franchise. A {@code null} {@code franchiseId}
     * means "no filter, return all branches"; a non-null value returns only that
     * franchise's branches. No pagination by design. An empty result is an emitted empty
     * list, never an error.
     *
     * @param franchiseId optional owning franchise identifier; {@code null} means no filter
     * @return a {@code Mono} emitting the list of matching branch responses
     */
    Mono<List<BranchResponse>> getBranches(Long franchiseId);

    /**
     * Renames an existing branch. Uses PUT semantics: the request carries the
     * single mandatory name attribute, so it fully replaces the stored value.
     *
     * @param branchId the identifier of the branch to rename
     * @param request  the rename payload, validated upstream
     * @return a {@code Mono} emitting the 200-worthy response of the renamed branch;
     *         errors with {@code ResourceNotFoundException} when the branch does not exist
     */
    Mono<BranchResponse> renameBranch(Long branchId, BranchRenameRequest request);
}