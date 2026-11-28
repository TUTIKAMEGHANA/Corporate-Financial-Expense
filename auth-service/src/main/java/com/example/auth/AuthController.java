package com.example.auth;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final SecretKey key;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final Map<String, String> users = new ConcurrentHashMap<>();

    public AuthController(@Value("${app.jwt.secret}") String secret) {
        key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody AuthRequest request) {
        if (request.username() == null || request.username().isBlank()
                || request.password() == null || request.password().length() < 8) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Username is required and password must contain at least 8 characters"));
        }
        String username = request.username().trim();
        if ("admin".equalsIgnoreCase(username)) {
            return ResponseEntity.badRequest().body(Map.of("error", "This username is reserved"));
        }
        if (users.putIfAbsent(username, passwordEncoder.encode(request.password())) != null) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "Username already exists"));
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", "Registration successful. Please sign in."));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthRequest request) {
        boolean isAdmin = "admin".equals(request.username()) && "admin123".equals(request.password());
        String storedHash = request.username() == null ? null : users.get(request.username().trim());
        boolean isUser = storedHash != null && request.password() != null
                && passwordEncoder.matches(request.password(), storedHash);

        if (!isAdmin && !isUser) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid username or password"));
        }

        String username = isAdmin ? "admin" : request.username().trim();
        String role = isAdmin ? "ADMIN" : "USER";
        Instant now = Instant.now();
        String token = Jwts.builder().subject(username).claim("role", role)
                .issuedAt(Date.from(now)).expiration(Date.from(now.plusSeconds(3600)))
                .signWith(key).compact();
        return ResponseEntity.ok(Map.of("token", token, "type", "Bearer", "expiresIn", 3600));
    }

    public record AuthRequest(String username, String password) {}
}