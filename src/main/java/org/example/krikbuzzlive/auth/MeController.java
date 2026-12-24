package org.example.krikbuzzlive.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** A protected endpoint, handy for checking that the JWT filter works. */
@RestController
@RequiredArgsConstructor
public class MeController {

    private final UserRepository users;

    @GetMapping("/api/me")
    public UserResponse me(@AuthenticationPrincipal Long userId) {
        return users.findById(userId)
                .map(UserResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
