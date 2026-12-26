package org.example.krikbuzzlive.auth;

// The contract: { "token": "...", "user": {...} }
public record AuthResponse(String token, UserResponse user) {}
