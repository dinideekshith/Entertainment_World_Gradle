package com.example.demo.controller;

import com.example.demo.dto.AuthResponse;
import com.example.demo.dto.LoginRequest;
import com.example.demo.model.UserRole;
import com.example.demo.service.RoleAuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth/users")
public class UserAuthController {

    private final RoleAuthService roleAuthService;

    public UserAuthController(RoleAuthService roleAuthService) {
        this.roleAuthService = roleAuthService;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest request) {
        return roleAuthService.login(UserRole.USER, request);
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody Map<String, String> body) {
        return roleAuthService.registerUser(
                body.get("fullName"),
                body.get("email"),
                body.get("password"),
                body.get("phone"),
                body.get("city"),
                body.get("preferredLanguages"),
                body.get("referralCode")
        );
    }
}
