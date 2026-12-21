package com.dinecentral.hello;

import java.time.Instant;

/**
 * DTO (Data Transfer Object): the exact shape we choose to send over the API.
 * A Java `record` is a compact immutable class: the compiler generates the constructor,
 * getters and equals/hashCode for us. Jackson turns it into {"message": "...", "servedAt": "..."}.
 */
public record HelloResponse(String message, Instant servedAt) {
}
