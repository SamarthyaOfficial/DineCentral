package com.dinecentral.auth;

public record AuthResponse(String token, long expiresInSeconds, UserDto user) {
}
