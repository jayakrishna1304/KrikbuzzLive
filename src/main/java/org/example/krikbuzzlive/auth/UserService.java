package org.example.krikbuzzlive.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository repo;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;

    public AuthResponse signup(SignupRequest req) {
        String email = req.email().trim().toLowerCase();
        if (repo.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
        User user = User.builder()                       // a NEW object for every request
                .name(req.name().trim())
                .email(email)
                .password(encoder.encode(req.password()))  // BCrypt hash, never plain text
                .role(Role.FAN)                           // everyone who signs up is a fan
                .build();
        try {
            user = repo.save(user);
        } catch (DataIntegrityViolationException e) {   // two signups with the same email at the same moment
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
        return new AuthResponse(jwtService.generate(user), UserResponse.from(user));
    }

    public AuthResponse login(LoginRequest req) {
        String email = req.email().trim().toLowerCase();
        User user = repo.findByEmail(email)
                .filter(User::isEnabled)
                .filter(u -> encoder.matches(req.password(), u.getPassword()))
                // same message for "no such email" and "wrong password", so attackers learn nothing
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        return new AuthResponse(jwtService.generate(user), UserResponse.from(user));
    }
}
