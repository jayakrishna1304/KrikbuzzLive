
package org.example.krikbuzzlive.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;


    // 1. Successful signup

    @Test
    void signup_shouldReturnCreatedWhenRegistrationIsSuccessful() throws Exception {

        SignupRequest request = new SignupRequest(
                "Jayakrishna",
                "jaya@gmail.com",
                "password123"
        );

        AuthResponse response = new AuthResponse(
                "test-jwt-token",
                new UserResponse(
                        1L,
                        "Jayakrishna",
                        "jaya@gmail.com",
                        Role.FAN
                )
        );

        when(userService.signup(any(SignupRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value("test-jwt-token"))
                .andExpect(jsonPath("$.user.email").value("jaya@gmail.com"));

        verify(userService).signup(any(SignupRequest.class));
    }


    // 2. Signup with invalid email

    @Test
    void signup_shouldReturnBadRequestWhenEmailIsInvalid() throws Exception {

        SignupRequest request = new SignupRequest(
                "Jayakrishna",
                "invalid-email",
                "password123"
        );

        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }


    // 3. Signup with blank name

    @Test
    void signup_shouldReturnBadRequestWhenNameIsBlank() throws Exception {

        SignupRequest request = new SignupRequest(
                " ",
                "jaya@gmail.com",
                "password123"
        );

        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }


    // 4. Successful login

    @Test
    void login_shouldReturnTokenWhenCredentialsAreValid() throws Exception {

        LoginRequest request = new LoginRequest(
                "jaya@gmail.com",
                "password123"
        );

        AuthResponse response = new AuthResponse(
                "test-jwt-token",
                new UserResponse(
                        1L,
                        "Jayakrishna",
                        "jaya@gmail.com",
                        Role.FAN
                )
        );

        when(userService.login(any(LoginRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("test-jwt-token"))
                .andExpect(jsonPath("$.user.email").value("jaya@gmail.com"));

        verify(userService).login(any(LoginRequest.class));
    }


    // 5. Login with blank password

    @Test
    void login_shouldReturnBadRequestWhenPasswordIsBlank() throws Exception {

        LoginRequest request = new LoginRequest(
                "jaya@gmail.com",
                " "
        );

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }


    // 6. Login with invalid credentials

    @Test
    void login_shouldReturnUnauthorizedWhenCredentialsAreInvalid() throws Exception {

        LoginRequest request = new LoginRequest(
                "jaya@gmail.com",
                "wrongpassword"
        );

        when(userService.login(any(LoginRequest.class)))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid email or password"
                ));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());

        verify(userService).login(any(LoginRequest.class));
    }
}
