package org.example.krikbuzzlive.auth;

// What the outside world may see about a user. Never includes the password hash.
public record UserResponse(Long id, String name, String email, Role role) {

    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getRole());
    }
}
