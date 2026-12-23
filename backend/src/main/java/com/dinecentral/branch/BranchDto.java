package com.dinecentral.branch;

public record BranchDto(Long id, String name, String address, String phone) {

    static BranchDto from(Branch b) {
        return new BranchDto(b.getId(), b.getName(), b.getAddress(), b.getPhone());
    }
}
