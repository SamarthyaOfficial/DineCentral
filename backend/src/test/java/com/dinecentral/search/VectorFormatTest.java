package com.dinecentral.search;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Locale;
import org.junit.jupiter.api.Test;

class VectorFormatTest {

    @Test
    void formatsAsABracketedCommaSeparatedList() {
        assertThat(VectorFormat.toLiteral(new float[]{0.5f, -1f, 0.123456789f})).isEqualTo("[0.500000,-1.000000,0.123457]");
    }

    @Test
    void alwaysUsesADotAsTheDecimalSeparatorWhateverTheComputerLanguage() {
        Locale before = Locale.getDefault();
        try {
            Locale.setDefault(Locale.GERMANY); // would print 0,5 with the default formatter
            assertThat(VectorFormat.toLiteral(new float[]{0.5f})).isEqualTo("[0.500000]");
        } finally {
            Locale.setDefault(before);
        }
    }

    @Test
    void emptyVectorIsEmptyBrackets() {
        assertThat(VectorFormat.toLiteral(new float[0])).isEqualTo("[]");
    }
}
