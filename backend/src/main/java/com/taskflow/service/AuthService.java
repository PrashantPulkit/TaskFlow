package com.taskflow.service;

import com.taskflow.dto.request.*;
import com.taskflow.dto.response.*;
import com.taskflow.entity.User;
import com.taskflow.exception.*;
import com.taskflow.repository.UserRepository;
import com.taskflow.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class AuthService {
    private final UserRepository users; private final PasswordEncoder encoder; private final JwtService jwt;
    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.users = users; this.encoder = encoder; this.jwt = jwt;
    }
    public AuthResponse register(RegisterRequest r) {
        String email = r.email().trim().toLowerCase();
        if (users.existsByEmail(email)) throw new IllegalArgumentException("Email already registered");
        User u = new User();
        u.setName(r.name().trim()); u.setEmail(email); u.setPasswordHash(encoder.encode(r.password()));
        u = users.save(u);
        return new AuthResponse(jwt.generate(u.getId()), toDto(u));
    }
    public AuthResponse login(LoginRequest r) {
        User u = users.findByEmail(r.email().trim().toLowerCase())
            .filter(x -> encoder.matches(r.password(), x.getPasswordHash()))
            .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));
        return new AuthResponse(jwt.generate(u.getId()), toDto(u));
    }
    public UserResponse me(String id) {
        return toDto(users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found")));
    }
    public List<UserResponse> search(String email) {
        String query = email == null ? "" : email.trim().toLowerCase();
        if (query.isBlank()) return List.of();
        return users.findAll().stream()
            .filter(u -> u.getEmail().toLowerCase().contains(query) || u.getName().toLowerCase().contains(query))
            .limit(10)
            .map(this::toDto)
            .toList();
    }
    private UserResponse toDto(User u) { return new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getAvatarUrl()); }
}
