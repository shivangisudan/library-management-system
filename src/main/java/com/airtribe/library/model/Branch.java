package com.airtribe.library.model;

import java.util.Objects;

/** A physical library branch. Copies are assigned to exactly one branch at a time. */
public class Branch {

    private final String branchId;
    private final String name;

    public Branch(String branchId, String name) {
        this.branchId = Objects.requireNonNull(branchId, "branchId");
        this.name = Objects.requireNonNull(name, "name");
    }

    public String getBranchId() {
        return branchId;
    }

    public String getName() {
        return name;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Branch branch)) {
            return false;
        }
        return branchId.equals(branch.branchId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(branchId);
    }

    @Override
    public String toString() {
        return "Branch{branchId='%s', name='%s'}".formatted(branchId, name);
    }
}
