package com.dinecentral.search;

/**
 * Turns text into its "coordinates on the map of meanings": a list of numbers (a vector).
 * Our own tiny interface, so the rest of the app never touches the AI library directly, and
 * tests can plug in a fake. Same "depend on an interface" idea as PaymentGateway.
 */
public interface TextEmbedder {

    /** Number of coordinates every vector has (the model's "dimensions"). */
    int DIMENSIONS = 384;

    float[] embed(String text);
}
