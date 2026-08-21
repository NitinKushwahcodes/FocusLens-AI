package com.focuslens.controller;

import com.focuslens.dto.AuthResponse;
import com.focuslens.dto.LoginRequest;
import com.focuslens.dto.RegisterRequest;
import com.focuslens.entity.User;
import com.focuslens.security.JwtUtil;
import com.focuslens.service.AuthService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthService authService;
    private final JwtUtil jwtUtil;

    public AuthController(AuthService authService, JwtUtil jwtUtil) {
        this.authService = authService;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/auth/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request, HttpServletResponse response) {
        AuthResponse authResponse = authService.register(request);

        // Generate web token for cookie
        String webToken = jwtUtil.generateWebToken(authResponse.getId(), authResponse.getEmail());
        addJwtCookie(response, webToken, (int) (jwtUtil.getWebExpirationMs() / 1000));

        return ResponseEntity.status(HttpStatus.CREATED).body(authResponse);
    }

    @PostMapping("/auth/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
        AuthResponse authResponse = authService.login(request);

        // Generate web token for cookie
        String webToken = jwtUtil.generateWebToken(authResponse.getId(), authResponse.getEmail());
        addJwtCookie(response, webToken, (int) (jwtUtil.getWebExpirationMs() / 1000));

        return ResponseEntity.ok(authResponse);
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<Map<String, String>> logout(HttpServletResponse response) {
        addJwtCookie(response, "", 0);
        return ResponseEntity.ok(Collections.singletonMap("message", "logged out"));
    }

    @DeleteMapping("/user/account")
    public ResponseEntity<Map<String, String>> deleteAccount(@AuthenticationPrincipal User user, HttpServletResponse response) {
        authService.deleteAccount(user);
        addJwtCookie(response, "", 0);
        return ResponseEntity.ok(Collections.singletonMap("message", "account deleted successfully"));
    }

    private void addJwtCookie(HttpServletResponse response, String token, int maxAgeSeconds) {
        ResponseCookie cookie = ResponseCookie.from("jwt_token", token)
                .httpOnly(true)
                .secure(true)
                .sameSite("None")
                .path("/")
                .maxAge(maxAgeSeconds)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
