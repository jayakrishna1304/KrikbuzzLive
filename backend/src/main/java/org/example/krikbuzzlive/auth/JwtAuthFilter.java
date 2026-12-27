
package org.example.krikbuzzlive.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository users;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain
    ) throws ServletException, IOException {

        String header = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (header != null && header.startsWith("Bearer ")) {

            String token = header.substring(7);

            try {
                Claims claims = jwtService.parse(token);

                Long userId = Long.valueOf(claims.getSubject());

                users.findById(userId)
                        .filter(User::isEnabled)
                        .ifPresent(user -> {

                            // Required by controllers using @RequestAttribute("userId").
                            request.setAttribute("userId", user.getId());

                            var authorities = List.of(
                                    new SimpleGrantedAuthority(
                                            "ROLE_" + user.getRole().name()
                                    )
                            );

                            var authentication =
                                    new UsernamePasswordAuthenticationToken(
                                            user.getId(),
                                            null,
                                            authorities
                                    );

                            SecurityContextHolder.getContext()
                                    .setAuthentication(authentication);
                        });

            } catch (JwtException | IllegalArgumentException e) {

                SecurityContextHolder.clearContext();

                // Do not expose token or sensitive validation details.
                logger.debug("JWT authentication failed.");
            }
        }

        try {
            chain.doFilter(request, response);
        } finally {
            // Prevent authentication leaking between requests.
            SecurityContextHolder.clearContext();
        }
    }
}
