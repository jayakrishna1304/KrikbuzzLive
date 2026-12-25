
package org.example.krikbuzzlive.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository repo;

    @Mock
    private PasswordEncoder encoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private UserService userService;

    private SignupRequest signupRequest;
    private LoginRequest loginRequest;
    private User savedUser;

    @BeforeEach
    void setUp() {

        signupRequest = new SignupRequest(
                " Jayakrishna ",
                " JAYA@GMAIL.COM ",
                "password123"
        );

        loginRequest = new LoginRequest(
                " JAYA@GMAIL.COM ",
                "password123"
        );

        savedUser = User.builder()
                .id(1L)
                .name("Jayakrishna")
                .email("jaya@gmail.com")
                .password("encodedPassword")
                .role(Role.FAN)
                .enabled(true)
                .build();
    }

    // ================= SIGNUP TESTS =================

    @Test
    void signup_shouldRegisterUserSuccessfully() {

        // Arrange
        when(repo.existsByEmail("jaya@gmail.com"))
                .thenReturn(false);

        when(encoder.encode("password123"))
                .thenReturn("encodedPassword");

        when(repo.save(any(User.class)))
                .thenReturn(savedUser);

        when(jwtService.generate(savedUser))
                .thenReturn("mock-jwt-token");

        // Act
        AuthResponse response = userService.signup(signupRequest);

        // Assert
        assertNotNull(response);
        assertEquals("mock-jwt-token", response.token());

        assertEquals(1L, response.user().id());
        assertEquals("Jayakrishna", response.user().name());
        assertEquals("jaya@gmail.com", response.user().email());
        assertEquals(Role.FAN, response.user().role());

        verify(repo).existsByEmail("jaya@gmail.com");
        verify(encoder).encode("password123");
        verify(repo).save(any(User.class));
        verify(jwtService).generate(savedUser);
    }

    @Test
    void signup_shouldThrowConflictWhenEmailAlreadyExists() {

        // Arrange
        when(repo.existsByEmail("jaya@gmail.com"))
                .thenReturn(true);

        // Act
        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> userService.signup(signupRequest)
                );

        // Assert
        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(repo, never()).save(any(User.class));
        verify(encoder, never()).encode(anyString());
        verify(jwtService, never()).generate(any(User.class));
    }

    @Test
    void signup_shouldHandleConcurrentDuplicateEmail() {

        // Arrange
        when(repo.existsByEmail("jaya@gmail.com"))
                .thenReturn(false);

        when(encoder.encode("password123"))
                .thenReturn("encodedPassword");

        when(repo.save(any(User.class)))
                .thenThrow(
                        new DataIntegrityViolationException("Duplicate email")
                );

        // Act
        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> userService.signup(signupRequest)
                );

        // Assert
        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(repo).save(any(User.class));
        verify(jwtService, never()).generate(any(User.class));
    }

    // ================= LOGIN TESTS =================

    @Test
    void login_shouldAuthenticateUserSuccessfully() {

        // Arrange
        when(repo.findByEmail("jaya@gmail.com"))
                .thenReturn(Optional.of(savedUser));

        when(encoder.matches("password123", "encodedPassword"))
                .thenReturn(true);

        when(jwtService.generate(savedUser))
                .thenReturn("mock-jwt-token");

        // Act
        AuthResponse response = userService.login(loginRequest);

        // Assert
        assertNotNull(response);
        assertEquals("mock-jwt-token", response.token());

        assertEquals("jaya@gmail.com", response.user().email());
        assertEquals(Role.FAN, response.user().role());

        verify(repo).findByEmail("jaya@gmail.com");
        verify(encoder).matches("password123", "encodedPassword");
        verify(jwtService).generate(savedUser);
    }

    @Test
    void login_shouldRejectUnknownEmail() {

        // Arrange
        when(repo.findByEmail("jaya@gmail.com"))
                .thenReturn(Optional.empty());

        // Act
        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> userService.login(loginRequest)
                );

        // Assert
        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());

        verify(encoder, never()).matches(anyString(), anyString());
        verify(jwtService, never()).generate(any(User.class));
    }

    @Test
    void login_shouldRejectWrongPassword() {

        // Arrange
        when(repo.findByEmail("jaya@gmail.com"))
                .thenReturn(Optional.of(savedUser));

        when(encoder.matches("password123", "encodedPassword"))
                .thenReturn(false);

        // Act
        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> userService.login(loginRequest)
                );

        // Assert
        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());

        verify(jwtService, never()).generate(any(User.class));
    }

    @Test
    void login_shouldRejectDisabledUser() {

        // Arrange
        User disabledUser = User.builder()
                .id(2L)
                .name("Disabled User")
                .email("jaya@gmail.com")
                .password("encodedPassword")
                .role(Role.FAN)
                .enabled(false)
                .build();

        when(repo.findByEmail("jaya@gmail.com"))
                .thenReturn(Optional.of(disabledUser));

        // Act
        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> userService.login(loginRequest)
                );

        // Assert
        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());

        verify(encoder, never()).matches(anyString(), anyString());
        verify(jwtService, never()).generate(any(User.class));
    }
}
