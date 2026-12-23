package com.dinecentral.auth;

import com.dinecentral.user.Role;

/**
 * "Who is making this request", as seen by controllers after the JWT filter ran.
 * It is deliberately tiny: just what the token proves (id, role), not the whole User row.
 */
public record AuthUser(Long id, Role role) {
}
