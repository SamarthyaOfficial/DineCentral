package com.dinecentral.search;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DishTextTest {

    @Test
    void combinesNameDescriptionAndTasteWords() {
        assertThat(DishText.of("Diavola", "Spicy salami pizza.", "spicy,fiery"))
                .isEqualTo("Diavola. Spicy salami pizza. Taste: spicy, fiery.");
    }

    @Test
    void copesWithMissingParts() {
        assertThat(DishText.of("Cola", null, null)).isEqualTo("Cola.");
        assertThat(DishText.of("Cola", "  ", "")).isEqualTo("Cola.");
    }

    @Test
    void fingerprintChangesWhenTheTextChangesAndOnlyThen() {
        String a = DishText.fingerprint("Cola. Sweet.");
        assertThat(DishText.fingerprint("Cola. Sweet.")).isEqualTo(a);
        assertThat(DishText.fingerprint("Cola. Very sweet.")).isNotEqualTo(a);
        assertThat(a).hasSize(64); // SHA-256 as hex
    }
}
