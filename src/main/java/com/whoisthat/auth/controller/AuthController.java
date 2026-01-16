package com.whoisthat.auth.controller;

import com.whoisthat.auth.context.UserContext;
import com.whoisthat.auth.dto.LoginRequest;
import com.whoisthat.auth.models.User;
import com.whoisthat.auth.repo.UserRepo;
import com.whoisthat.auth.util.JwtUtil;
import com.whoisthat.auth.util.PasswordUtil;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class AuthController {
    private final UserRepo userRepo;

    @PostMapping("/auth/register")
    public String register(@RequestBody LoginRequest request) {
        
        if (userRepo.findByUsername(request.username).isPresent()) {
            throw new RuntimeException("Username already exists");
        }

        User user = new User();
        user.setUsername(request.username);
        user.setPasswordHash(PasswordUtil.hash(request.password));
        
        user = userRepo.save(user);
        
        return JwtUtil.generateToken(user.getId(), user.getUsername());
    }

    @PostMapping("/auth/login")
    public String login(@RequestBody LoginRequest request) {

        User user = userRepo
                .findByUsername(request.username)
                .orElseThrow(() -> new RuntimeException("Invalid credentials"));

        if (!PasswordUtil.matches(request.password, user.getPasswordHash())) {
            throw new RuntimeException("Invalid credentials");
        }

        return JwtUtil.generateToken(user.getId(), user.getUsername());
    }


    @GetMapping("/private")
    public String privateEndpoint() {

        var user = UserContext.get();

        return "Hello " + user.username + " (userId=" + user.userId + ")";
    }
}