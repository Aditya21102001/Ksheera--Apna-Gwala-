package com.ksheera.user;

import com.ksheera.user.dto.AuthDtos.AuthResponse;
import com.ksheera.user.dto.AuthDtos.LoginRequest;
import com.ksheera.user.dto.AuthDtos.RefreshRequest;
import com.ksheera.user.dto.AuthDtos.RegisterRequest;
import com.ksheera.user.dto.AuthDtos.UserDto;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest req) {
        return authService.register(req);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest req) {
        return authService.refresh(req.refreshToken());
    }

    @GetMapping("/me")
    public UserDto me(@AuthenticationPrincipal User user) {
        return AuthService.toDto(user);
    }
}
