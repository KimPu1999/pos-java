package com.pos.system.auth;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.UUID;

public final class AuthDtos { private AuthDtos() {}
    public record RegisterRequest(@NotBlank @Size(max=100) String firstName, @NotBlank @Size(max=100) String lastName, @NotBlank @Email @Size(max=320) String email, @Pattern(regexp="^\\+?[0-9 ()-]{7,30}$") String phone, @NotBlank @Size(min=12,max=128) String password, @NotBlank String passwordConfirmation) {}
    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password, String clientType, String deviceLabel) {}
    public record RefreshRequest(@NotBlank String refreshToken) {}
    public record TokenResponse(String accessToken, String refreshToken, String tokenType, long expiresIn, boolean mfaRequired) {}
    public record UserResponse(UUID id, String firstName, String lastName, String email, String phone, AccountStatus status, Instant emailVerifiedAt, Instant lastLoginAt, boolean mfaEnabled) { static UserResponse from(UserEntity u){return new UserResponse(u.getId(),u.getFirstName(),u.getLastName(),u.getEmail(),u.getPhone(),u.getStatus(),u.getEmailVerifiedAt(),u.getLastLoginAt(),u.isMfaEnabled());} }
    public record MessageResponse(String message) {}
    public record PasswordRequest(@NotBlank String password, @NotBlank String passwordConfirmation) {}
    public record ChangePasswordRequest(@NotBlank String currentPassword, @NotBlank @Size(min=12,max=128) String newPassword, @NotBlank String passwordConfirmation) {}
    public record EmailTokenRequest(@NotBlank String token) {}
    public record SessionResponse(UUID id, String deviceLabel, ClientType clientType, String userAgent, Instant createdAt, Instant lastActivityAt, Instant expiresAt, boolean current) {}
}
