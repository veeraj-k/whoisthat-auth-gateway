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
//@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {
    private final UserRepo userRepo;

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