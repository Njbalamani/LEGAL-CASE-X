package com.legalcasex.auth.dto;

import com.legalcasex.common.enums.Enums.ClientType;
import com.legalcasex.common.enums.Enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {
    }

    public record RegisterRequest(
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 100) String password,
            @Size(max = 40) String phone,
            @NotNull ClientType clientType,
            @Size(max = 180) String organizationName
    ) {
    }

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 8, max = 100) String newPassword
    ) {
    }

    public record UserView(
            Long id, String email, String fullName, Role role, String phone,
            String designation, Long clientId, Long lawyerId
    ) {
    }

    public record LoginResponse(
            String token, String tokenType, long expiresIn, UserView user
    ) {
    }
}
