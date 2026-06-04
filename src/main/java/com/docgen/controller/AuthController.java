package com.docgen.controller;

import com.docgen.repository.TenantRepository;
import com.docgen.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final TenantRepository tenantRepository;
    private final JwtTokenProvider jwtProvider;

    /**
     * Exchange an API key for a JWT Bearer token.
     * Header: X-Api-Key: <your-api-key>
     */
    @PostMapping("/token")
    public ResponseEntity<?> getToken(@RequestHeader("X-Api-Key") String apiKey) {
        return tenantRepository.findByApiKey(apiKey)
                .filter(t -> t.isActive())
                .map(tenant -> {
                    String token = jwtProvider.generate(tenant.getId().toString());
                    return ResponseEntity.ok(Map.of(
                            "token", token,
                            "tenantId", tenant.getId(),
                            "tenantName", tenant.getName()
                    ));
                })
                .orElse(ResponseEntity.status(401).build());
    }
}
