package com.dinecentral.auth;

import com.dinecentral.user.User;

/** What we reveal about a user. Notice: no passwordHash, ever. */
public record UserDto(Long id, String email, String fullName, String role, Long branchId, boolean googleLinked) {

    public static UserDto from(User u) {
        return new UserDto(u.getId(), u.getEmail(), u.getFullName(), u.getRole().name(), u.getBranchId(), u.getGoogleSub() != null);
    }
}
