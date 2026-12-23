# 0007: Stateless JWT authentication, stored in localStorage

**Status:** accepted

**Context:** A REST API consumed by a browser SPA, with three roles (CUSTOMER, STAFF, MANAGER).

**Decision:**
- Passwords stored as BCrypt hashes. Login returns a signed JWT (HS256, 60 min) carrying user id and role.
- A filter verifies the token on every request; Spring Security runs STATELESS with **deny-by-default** rules.
- The browser keeps the token in `localStorage` and sends it as `Authorization: Bearer ...`.

**Why:**
- No server-side session: any backend instance can verify a token with just the secret, so scaling out needs no shared session store.
- Sending the token explicitly in a header means classic CSRF does not apply, so CSRF protection is disabled on purpose.

**Trade-offs (be ready to discuss these):**
- **Revocation:** a JWT is valid until it expires. Mitigation: short lifetime. Real fix: refresh tokens + a deny-list, or server sessions.
- **localStorage and XSS:** any injected script can read the token. An `httpOnly`, `SameSite` cookie is safer against theft but brings CSRF back into play. We chose the simpler model, keep the lifetime short, and never render untrusted HTML.
- **Role in the token:** a role change only takes effect when the token expires.
- **Shared secret (HS256):** every verifier can also forge tokens. With several services, prefer asymmetric keys (RS256/ES256).
- **Login hardening not done yet:** no rate limiting or lockout; generic error message avoids user enumeration.
