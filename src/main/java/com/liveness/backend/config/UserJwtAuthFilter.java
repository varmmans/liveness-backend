package com.liveness.backend.config;

import com.liveness.backend.service.UserJwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.lang.NonNull;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class UserJwtAuthFilter extends OncePerRequestFilter {

    private final UserJwtService userJwtService;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);

            userJwtService.validateToken(token).ifPresent(claims -> {
                Long userId = Long.parseLong(claims.getSubject());

                // Build authorities: always add ROLE_USER
                List<SimpleGrantedAuthority> authorities = new ArrayList<>();
                authorities.add(new SimpleGrantedAuthority("ROLE_USER"));

                // Preserve ROLE_API_CLIENT if API key was already validated in this request
                Authentication existing = SecurityContextHolder.getContext().getAuthentication();
                if (existing != null && existing.isAuthenticated()) {
                    existing.getAuthorities().stream()
                            .filter(a -> a.getAuthority().equals("ROLE_API_CLIENT"))
                            .map(a -> new SimpleGrantedAuthority(a.getAuthority()))
                            .forEach(authorities::add);
                }

                SecurityContextHolder.getContext().setAuthentication(
                        new UsernamePasswordAuthenticationToken(userId, null, authorities)
                );
            });
        }

        filterChain.doFilter(request, response);
    }
}
