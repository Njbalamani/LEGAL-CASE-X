package com.legalcasex.users.dto;

import com.legalcasex.common.enums.Enums.Role;
import com.legalcasex.users.entity.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class UserDtos {

    private UserDtos() {
    }

    public record UserCreateRequest(
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 100) String password,
            @Size(max = 40) String phone,
            @Size(max = 120) String designation,
            @NotNull Role role
    ) {
    }

    public record UserUpdateRequest(
            @NotBlank @Size(max = 150) String fullName,
            @Size(max = 40) String phone,
            @Size(max = 120) String designation,
            @NotNull Role role,
            @NotNull Boolean enabled
    ) {
    }

    public record ResetPasswordRequest(@NotBlank @Size(min = 8, max = 100) String newPassword) {
    }

    public record UserResponse(Long id, String email, String fullName, String phone,
                               String designation, Role role, boolean enabled,
                               Instant lastLoginAt, Instant createdAt, Long clientId, Long lawyerId) {
        public static UserResponse from(User user, Long clientId, Long lawyerId) {
            return new UserResponse(user.getId(), user.getEmail(), user.getFullName(), user.getPhone(),
                    user.getDesignation(), user.getRole(), user.isEnabled(), user.getLastLoginAt(),
                    user.getCreatedAt(), clientId, lawyerId);
        }
    }
}
