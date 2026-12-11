package com.example.epamnequitechnicaltest.franchise.service;

import com.example.epamnequitechnicaltest.franchise.dto.BranchRequest;
import com.example.epamnequitechnicaltest.franchise.dto.BranchResponse;
import reactor.core.publisher.Mono;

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
}