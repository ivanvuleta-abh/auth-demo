package com.example.authdemo;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DemoController {

    record LoginRequest(String username, String password) {}

    record TokenResponse(String token, long expiresIn) {}

    record UserInfo(String username, List<String> roles, Instant expiresAt) {}

    private final AuthenticationManager authenticationManager;
    private final JwtEncoder jwtEncoder;
    private final Duration tokenTtl;

    DemoController(AuthenticationManager authenticationManager, JwtEncoder jwtEncoder,
                   @Value("${jwt.ttl}") Duration tokenTtl) {
        this.authenticationManager = authenticationManager;
        this.jwtEncoder = jwtEncoder;
        this.tokenTtl = tokenTtl;
    }

    @GetMapping("/public")
    Map<String, String> publicInfo() {
        return Map.of("message", "public endpoint, no token required");
    }

    @PostMapping("/login")
    TokenResponse login(@RequestBody LoginRequest request) {
        Authentication auth = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password()));

        List<String> roles = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring("ROLE_".length()))
                .toList();

        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("auth-demo")
                .subject(auth.getName())
                .issuedAt(now)
                .expiresAt(now.plus(tokenTtl))
                .claim("roles", roles)
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new TokenResponse(token, tokenTtl.toSeconds());
    }

    @GetMapping("/me")
    UserInfo me(@AuthenticationPrincipal Jwt jwt) {
        return new UserInfo(jwt.getSubject(), jwt.getClaimAsStringList("roles"), jwt.getExpiresAt());
    }

    @GetMapping("/admin")
    Map<String, String> admin(@AuthenticationPrincipal Jwt jwt) {
        return Map.of("message", "admin access granted for " + jwt.getSubject());
    }

    @ExceptionHandler(AuthenticationException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    Map<String, String> loginFailed() {
        return Map.of("error", "invalid username or password");
    }
}
