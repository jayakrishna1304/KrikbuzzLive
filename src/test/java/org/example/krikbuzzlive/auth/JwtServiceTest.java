
package org.example.krikbuzzlive.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;

    private static final String SECRET =
            "my-test-secret-key-must-be-at-least-32-characters-long";

    @BeforeEach
    void setUp() {

        jwtService = new JwtService(SECRET, 1);
    }

    // ================= TOKEN GENERATION =================

    @Test
    void generate_shouldCreateValidJwtToken() {

        // Arrange
        User user = User.builder()
                .id(1L)
                .name("Jayakrishna")
                .email("jaya@gmail.com")
                .password("encodedPassword")
                .role(Role.FAN)
                .enabled(true)
                .build();

        // Act
        String token = jwtService.generate(user);

        // Assert
        assertNotNull(token);
        assertFalse(token.isBlank());

        Claims claims = jwtService.parse(token);

        assertEquals("1", claims.getSubject());
        assertEquals("jaya@gmail.com", claims.get("email"));
    }

    // ================= TOKEN PARSING =================

    @Test
    void parse_shouldExtractClaimsFromValidToken() {

        // Arrange
        User user = User.builder()
                .id(10L)
                .name("Test User")
                .email("test@gmail.com")
                .password("encodedPassword")
                .role(Role.FAN)
                .enabled(true)
                .build();

        String token = jwtService.generate(user);

        // Act
        Claims claims = jwtService.parse(token);

        // Assert
        assertEquals("10", claims.getSubject());
        assertEquals("test@gmail.com", claims.get("email"));
        assertNotNull(claims.getIssuedAt());
        assertNotNull(claims.getExpiration());
        assertTrue(claims.getExpiration().after(new Date()));
    }

    @Test
    void parse_shouldRejectTamperedToken() {

        // Arrange
        User user = User.builder()
                .id(1L)
                .name("Jayakrishna")
                .email("jaya@gmail.com")
                .password("encodedPassword")
                .role(Role.FAN)
                .enabled(true)
                .build();

        String token = jwtService.generate(user);

        String tamperedToken = token.substring(0, token.length() - 2)
                + "xx";

        // Act and Assert
        assertThrows(
                JwtException.class,
                () -> jwtService.parse(tamperedToken)
        );
    }

    @Test
    void parse_shouldRejectExpiredToken() {

        // Arrange
        JwtService expiredJwtService = new JwtService(SECRET, -1);

        User user = User.builder()
                .id(1L)
                .name("Jayakrishna")
                .email("jaya@gmail.com")
                .password("encodedPassword")
                .role(Role.FAN)
                .enabled(true)
                .build();

        String expiredToken = expiredJwtService.generate(user);

        // Act and Assert
        assertThrows(
                JwtException.class,
                () -> jwtService.parse(expiredToken)
        );
    }

    @Test
    void parse_shouldRejectInvalidToken() {

        // Act and Assert
        assertThrows(
                JwtException.class,
                () -> jwtService.parse("this-is-not-a-valid-jwt")
        );
    }
}
