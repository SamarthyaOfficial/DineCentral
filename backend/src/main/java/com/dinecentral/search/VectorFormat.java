package com.dinecentral.search;

import java.util.Locale;

/** pgvector reads vectors as text like "[0.12,-0.5,0.33]". */
final class VectorFormat {

    private VectorFormat() {
    }

    static String toLiteral(float[] vector) {
        StringBuilder sb = new StringBuilder(vector.length * 10).append('[');
        for (int i = 0; i < vector.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(String.format(Locale.ROOT, "%.6f", vector[i])); // Locale.ROOT: always a dot, never a comma
        }
        return sb.append(']').toString();
    }
}
