package com.example.epamnequitechnicaltest.franchise.service.impl;

import com.example.epamnequitechnicaltest.franchise.dto.BranchRenameRequest;
import com.example.epamnequitechnicaltest.franchise.dto.BranchRequest;
import com.example.epamnequitechnicaltest.franchise.dto.BranchResponse;
import com.example.epamnequitechnicaltest.franchise.mapper.BranchMapper;
import com.example.epamnequitechnicaltest.franchise.repository.BranchRepository;
import com.example.epamnequitechnicaltest.franchise.repository.FranchiseRepository;
import com.example.epamnequitechnicaltest.franchise.service.BranchService;
import com.example.epamnequitechnicaltest.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Reactive implementation of {@link BranchService}.
 * <p>
 * The flow is a strictly sequential chain, NOT a {@code Mono.zip} composition: the
 * {@code save} call depends on the outcome of the existence check, so the two calls
 * cannot run concurrently. {@code Mono.zip} subscribes to its sources in parallel and
 * would attempt the insert even when the franchise does not exist; the sequential
 * {@code flatMap} (or {@code then} + chained save) preserves the "check first, then
 * save" ordering while still never blocking.
 */
@Service
@RequiredArgsConstructor
public class BranchServiceImpl implements BranchService {

    private final FranchiseRepository franchiseRepository;

    private final BranchRepository branchRepository;

    private final BranchMapper branchMapper;

    @Override
    public Mono<BranchResponse> addBranch(Long franchiseId, BranchRequest request) {
        return franchiseRepository.existsById(franchiseId)
                .flatMap(franchiseExists -> {
                    if (!franchiseExists) {
                        return Mono.error(new ResourceNotFoundException("Franchise", franchiseId));
                    }
                    return branchRepository.save(branchMapper.toEntity(franchiseId, request))
                            .map(branchMapper::toResponse);
                });
    }

    @Override
    public Mono<List<BranchResponse>> getBranches(Long franchiseId) {
        return Mono.defer(() -> {
            var branches = franchiseId == null
                    ? branchRepository.findAll()
                    : branchRepository.findByFranchiseId(franchiseId);
            return branches.map(branchMapper::toResponse).collectList();
        });
    }

    /**
     * {@inheritDoc}
     * <p>
     * A plain read-modify-write chain: find, mutate the name, save. {@code Mono.zip}
     * does not apply here because the two steps are strictly dependent (the save needs
     * the entity produced by the find); zip would only parallelize independent publishers.
     */
    @Override
    public Mono<BranchResponse> renameBranch(Long branchId, BranchRenameRequest request) {
        return branchRepository.findById(branchId)
                .switchIfEmpty(Mono.error(new ResourceNotFoundException("Branch", branchId)))
                .flatMap(branch -> {
                    branch.setName(request.name());
                    return branchRepository.save(branch);
                })
                .map(branchMapper::toResponse);
    }
}