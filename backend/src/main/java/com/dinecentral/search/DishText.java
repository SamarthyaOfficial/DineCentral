package com.dinecentral.search;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Builds the exact text we embed for a dish, and a fingerprint of it. */
final class DishText {

    private DishText() {
    }

    /** "Margherita. The original Neapolitan pizza... Taste: cheesy, mild, herby, comfort." */
    static String of(String name, String details, String tasteTags) {
        StringBuilder sb = new StringBuilder(name).append('.');
        if (details != null && !details.isBlank()) sb.append(' ').append(details.trim());
        if (tasteTags != null && !tasteTags.isBlank()) {
            sb.append(" Taste: ").append(tasteTags.replace(",", ", ")).append('.');
        }
        return sb.toString();
    }

    /** SHA-256 fingerprint: if the text changes, the fingerprint changes, and we re-embed that dish. */
    static String fingerprint(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e); // every JVM has SHA-256
        }
    }
}
