package com.focuslens.service;

import com.focuslens.dto.AuthResponse;
import com.focuslens.dto.LoginRequest;
import com.focuslens.dto.RegisterRequest;
import com.focuslens.entity.User;
import com.focuslens.exception.BadRequestException;
import com.focuslens.exception.ResourceNotFoundException;
import com.focuslens.exception.UnauthorizedException;
import com.focuslens.repository.ActivityLogRepository;
import com.focuslens.repository.DailySummaryRepository;
import com.focuslens.repository.ScreenshotRepository;
import com.focuslens.repository.UserRepository;
import com.focuslens.security.JwtUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final ActivityLogRepository activityLogRepository;
    private final ScreenshotRepository screenshotRepository;
    private final DailySummaryRepository dailySummaryRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthService(UserRepository userRepository,
                       ActivityLogRepository activityLogRepository,
                       ScreenshotRepository screenshotRepository,
                       DailySummaryRepository dailySummaryRepository,
                       PasswordEncoder passwordEncoder,
                       JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.activityLogRepository = activityLogRepository;
        this.screenshotRepository = screenshotRepository;
        this.dailySummaryRepository = dailySummaryRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String cleanEmail = request.getEmail().trim().toLowerCase();
        String cleanUsername = request.getUsername().trim();

        if (userRepository.existsByEmail(cleanEmail)) {
            throw new BadRequestException("Email is already registered: " + cleanEmail);
        }
        if (userRepository.existsByUsername(cleanUsername)) {
            throw new BadRequestException("Username is already taken: " + cleanUsername);
        }

        String passwordHash = passwordEncoder.encode(request.getPassword());
        User user = new User(cleanUsername, cleanEmail, passwordHash);
        user = userRepository.save(user);

        String token = jwtUtil.generateExtensionToken(user.getId(), user.getEmail());

        return new AuthResponse(user.getId(), user.getUsername(), user.getEmail(), token, "Registration successful");
    }

    public AuthResponse login(LoginRequest request) {
        String identifier = request.getEmail().trim();
        User user = userRepository.findByEmail(identifier.toLowerCase())
                .or(() -> userRepository.findByUsername(identifier))
                .orElseThrow(() -> new UnauthorizedException("Invalid credentials"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid credentials");
        }

        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new UnauthorizedException("Account is disabled");
        }

        String token = jwtUtil.generateExtensionToken(user.getId(), user.getEmail());
        return new AuthResponse(user.getId(), user.getUsername(), user.getEmail(), token, "Login successful");
    }

    @Transactional
    public void deleteAccount(User user) {
        User existing = userRepository.findById(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        // Cascade delete child entities
        activityLogRepository.deleteByUser(existing);
        screenshotRepository.deleteByUser(existing);
        dailySummaryRepository.deleteByUser(existing);
        userRepository.delete(existing);
    }
}
