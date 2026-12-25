package com.dinecentral.auth;

import java.util.Optional;

/** Checks the identity token Google gave the browser. A separate interface so tests can fake Google. */
public interface GoogleTokenVerifier {

    record Identity(String subject, String email, String name) {
    }

    /** @return who it is, or empty if the token is forged, expired, meant for another app or has an unverified email */
    Optional<Identity> verify(String idToken);
}
