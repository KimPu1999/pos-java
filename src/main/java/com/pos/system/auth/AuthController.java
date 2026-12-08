package com.pos.system.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;
import com.pos.system.common.api.ApiResponse;
import org.slf4j.MDC;
import com.pos.system.common.api.RequestIdFilter;
import com.pos.system.business.BusinessDtos;

@RestController @RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService auth; public AuthController(AuthService auth){this.auth=auth;}
    private String requestId(){return MDC.get(RequestIdFilter.MDC_KEY);} private UUID id(Jwt jwt){return UUID.fromString(jwt.getSubject());} private String ip(HttpServletRequest r){return r.getRemoteAddr();}
    @PostMapping("/register") public ApiResponse<AuthDtos.MessageResponse> register(@Valid @RequestBody AuthDtos.RegisterRequest r,HttpServletRequest req){return ApiResponse.of(auth.register(r,ip(req)),requestId());}
    @PostMapping("/login") public ApiResponse<AuthDtos.TokenResponse> login(@Valid @RequestBody AuthDtos.LoginRequest r,HttpServletRequest req){return ApiResponse.of(auth.login(r,ip(req),req.getHeader("User-Agent")),requestId());}
    @PostMapping("/refresh") public ApiResponse<AuthDtos.TokenResponse> refresh(@Valid @RequestBody AuthDtos.RefreshRequest r,HttpServletRequest req){return ApiResponse.of(auth.refresh(r.refreshToken(),ip(req)),requestId());}
    @PostMapping("/verify-email") public ApiResponse<AuthDtos.MessageResponse> verify(@Valid @RequestBody AuthDtos.EmailTokenRequest r){auth.verifyEmail(r.token());return ApiResponse.of(new AuthDtos.MessageResponse("Email verified."),requestId());}
    @PostMapping("/resend-verification") public ApiResponse<AuthDtos.MessageResponse> resend(@RequestParam String email,HttpServletRequest req){auth.resendVerification(email,ip(req));return ApiResponse.of(new AuthDtos.MessageResponse("If verification is required, instructions will be sent."),requestId());}
    @PostMapping("/forgot-password") public ApiResponse<AuthDtos.MessageResponse> forgot(@RequestParam String email){auth.forgotPassword(email);return ApiResponse.of(new AuthDtos.MessageResponse("If the account exists, reset instructions will be sent."),requestId());}
    @PostMapping("/reset-password") public ApiResponse<AuthDtos.MessageResponse> reset(@RequestParam String token,@Valid @RequestBody AuthDtos.PasswordRequest r){auth.resetPassword(token,r);return ApiResponse.of(new AuthDtos.MessageResponse("Password reset completed."),requestId());}
    @PreAuthorize("isAuthenticated") @PostMapping("/change-password") public ApiResponse<AuthDtos.MessageResponse> change(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody AuthDtos.ChangePasswordRequest r){auth.changePassword(id(jwt),r);return ApiResponse.of(new AuthDtos.MessageResponse("Password changed; sessions revoked."),requestId());}
    @PreAuthorize("isAuthenticated") @GetMapping("/me") public ApiResponse<AuthDtos.UserResponse> me(@AuthenticationPrincipal Jwt jwt){return ApiResponse.of(auth.profile(id(jwt)),requestId());}
    @PreAuthorize("isAuthenticated") @PostMapping("/logout") public ApiResponse<AuthDtos.MessageResponse> logout(@AuthenticationPrincipal Jwt jwt){auth.logout(id(jwt),UUID.fromString(jwt.getClaimAsString("sid")));return ApiResponse.of(new AuthDtos.MessageResponse("Logged out."),requestId());}
    @PreAuthorize("isAuthenticated") @PostMapping("/logout-all") public ApiResponse<AuthDtos.MessageResponse> logoutAll(@AuthenticationPrincipal Jwt jwt){auth.logoutAll(id(jwt));return ApiResponse.of(new AuthDtos.MessageResponse("All sessions revoked."),requestId());}
    @PreAuthorize("isAuthenticated") @GetMapping("/sessions") public ApiResponse<List<AuthDtos.SessionResponse>> sessions(@AuthenticationPrincipal Jwt jwt){return ApiResponse.of(auth.sessions(id(jwt),UUID.fromString(jwt.getClaimAsString("sid"))),requestId());}
    @PreAuthorize("isAuthenticated") @DeleteMapping("/sessions/{sessionId}") public ApiResponse<AuthDtos.MessageResponse> revoke(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID sessionId){auth.revokeSession(id(jwt),sessionId);return ApiResponse.of(new AuthDtos.MessageResponse("Session revoked."),requestId());}
    @PreAuthorize("isAuthenticated") @PostMapping("/switch-tenant") public ApiResponse<AuthDtos.TokenResponse> switchTenant(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody BusinessDtos.TenantSwitchRequest r){return ApiResponse.of(auth.switchTenant(id(jwt),UUID.fromString(jwt.getClaimAsString("sid")),r.businessId()),requestId());}
}
