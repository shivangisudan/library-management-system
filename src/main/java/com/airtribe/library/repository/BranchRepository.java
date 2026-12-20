package com.airtribe.library.repository;

import com.airtribe.library.model.Branch;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** In-memory store for library branches. */
public class BranchRepository {

    private final Map<String, Branch> branches = new LinkedHashMap<>();

    public Branch save(Branch branch) {
        branches.put(branch.getBranchId(), branch);
        return branch;
    }

    public Optional<Branch> findById(String branchId) {
        return Optional.ofNullable(branches.get(branchId));
    }

    public boolean existsById(String branchId) {
        return branches.containsKey(branchId);
    }

    public List<Branch> findAll() {
        return List.copyOf(branches.values());
    }
}
