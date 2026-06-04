package com.docgen.security;

import com.docgen.repository.TenantRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtProvider;
    private final TenantRepository tenantRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            if (jwtProvider.validate(token)) {
                try {
                    String tenantId = jwtProvider.extractTenantId(token);
                    tenantRepository.findById(UUID.fromString(tenantId)).ifPresent(tenant -> {
                        Authentication auth = new UsernamePasswordAuthenticationToken(
                                tenant, null, List.of());
                        SecurityContextHolder.getContext().setAuthentication(auth);
                    });
                } catch (Exception e) {
                    log.warn("Failed to authenticate JWT: {}", e.getMessage());
                }
            }
        }

        filterChain.doFilter(request, response);
    }
}
