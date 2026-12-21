package com.greenloop.web;

import com.greenloop.common.ApiResponse;
import com.greenloop.security.LoginUser;
import com.greenloop.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ApiResponse<Dtos.AuthView> register(@Valid @RequestBody Dtos.RegisterRequest request) {
        return ApiResponse.ok(authService.register(request));
    }

    @PostMapping("/login")
    public ApiResponse<Dtos.AuthView> login(@Valid @RequestBody Dtos.LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @GetMapping("/me")
    public ApiResponse<Dtos.UserView> me(@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.ok(authService.toView(authService.requireUser(user.id())));
    }
}
