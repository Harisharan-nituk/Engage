package com.engage.auth.controller;

import com.engage.auth.dto.AcceptInvitationRequest;
import com.engage.auth.dto.AuthResponse;
import com.engage.auth.dto.LoginRequest;
import com.engage.auth.dto.PasswordResetConfirmRequest;
import com.engage.auth.dto.PasswordResetRequest;
import com.engage.auth.dto.RefreshRequest;
import com.engage.auth.dto.RegisterRequest;
import com.engage.auth.service.AuthService;
import com.engage.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @Operation(summary = "Register an organization and its first administrator")
    public ApiResponse<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.ok("Organization registered", authService.register(request));
    }

    @PostMapping("/login")
    @Operation(summary = "Log in with email and password")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        return ApiResponse.ok("Login successful", authService.login(request, clientKey(httpRequest)));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rotate a refresh token and issue a new access token")
    public ApiResponse<AuthResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return ApiResponse.ok("Token refreshed", authService.refresh(request));
    }

    @PostMapping("/logout")
    @Operation(summary = "Revoke a refresh token")
    public ApiResponse<Void> logout(@RequestBody(required = false) RefreshRequest request) {
        authService.logout(request == null ? null : request.refreshToken());
        return ApiResponse.ok("Logged out", null);
    }

    @GetMapping("/me")
    @Operation(summary = "Return the current authenticated session")
    public ApiResponse<AuthResponse> me() {
        return ApiResponse.ok("Current session", authService.me());
    }

    @PostMapping("/2fa/setup")
    @Operation(summary = "Create an authenticator secret for the current user")
    public ApiResponse<java.util.Map<String, Object>> setupTotp() {
        return ApiResponse.ok("Authenticator secret created. Enable it with a current code.", authService.setupTotp());
    }

    @PostMapping("/2fa/enable")
    @Operation(summary = "Enable authenticator login after verifying a current code")
    public ApiResponse<java.util.Map<String, Object>> enableTotp(@RequestBody java.util.Map<String, String> request) {
        return ApiResponse.ok("Authenticator login enabled", authService.enableTotp(request.get("code")));
    }

    @PostMapping("/password-reset")
    @Operation(summary = "Request a password reset email when the email channel is ready")
    public ApiResponse<Void> requestPasswordReset(@Valid @RequestBody PasswordResetRequest request) {
        authService.requestPasswordReset(request);
        return ApiResponse.ok("If an account exists for this email, a password reset was requested. The email is sent only when the organization email channel is ready.", null);
    }

    @PostMapping("/password-reset/confirm")
    @Operation(summary = "Set a new password with a reset token")
    public ApiResponse<Void> confirmPasswordReset(@Valid @RequestBody PasswordResetConfirmRequest request) {
        authService.confirmPasswordReset(request);
        return ApiResponse.ok("Password updated", null);
    }

    @PostMapping("/invitations/accept")
    @Operation(summary = "Accept an organization invitation")
    public ApiResponse<AuthResponse> acceptInvitation(@Valid @RequestBody AcceptInvitationRequest request) {
        return ApiResponse.ok("Invitation accepted", authService.acceptInvitation(request));
    }

    private String clientKey(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
