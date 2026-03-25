package com.finsight.service;

import com.finsight.dto.AuthDTO.*;
import com.finsight.model.User;
import com.finsight.repository.UserRepository;
import com.finsight.security.JwtTokenProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    @Autowired private UserRepository    userRepo;
    @Autowired private PasswordEncoder   encoder;
    @Autowired private JwtTokenProvider  jwtProvider;
    @Autowired private AuthenticationManager authManager;

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        // Validate uniqueness
        if (userRepo.existsByUsername(req.getUsername()))
            throw new RuntimeException("Username already taken");
        if (userRepo.existsByEmail(req.getEmail()))
            throw new RuntimeException("Email already registered");

        // Build and save user — all fields set explicitly
        User user = new User();
        user.setUsername(req.getUsername().trim());
        user.setEmail(req.getEmail().trim().toLowerCase());
        user.setPasswordHash(encoder.encode(req.getPassword()));
        user.setRole(User.Role.USER);
        user.setIsActive(true);

        user = userRepo.save(user);

        String token = jwtProvider.generateToken(user.getUsername());
        return new AuthResponse(token, "Bearer",
                user.getId(), user.getUsername(),
                user.getEmail(), user.getRole().name());
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        // Authenticate — throws BadCredentialsException if wrong password
        Authentication auth = authManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        req.getUsernameOrEmail(), req.getPassword()));

        User user = userRepo
                .findByUsernameOrEmail(req.getUsernameOrEmail(), req.getUsernameOrEmail())
                .orElseThrow(() -> new RuntimeException("User not found"));

        String token = jwtProvider.generateToken(user.getUsername());
        return new AuthResponse(token, "Bearer",
                user.getId(), user.getUsername(),
                user.getEmail(), user.getRole().name());
    }
}