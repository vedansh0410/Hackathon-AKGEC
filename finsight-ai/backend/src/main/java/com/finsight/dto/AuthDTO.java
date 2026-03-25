package com.finsight.dto;

import jakarta.validation.constraints.*;
import lombok.*;

public class AuthDTO {

    @Data
    public static class RegisterRequest {
        @NotBlank @Size(min=3, max=50)
        private String username;

        @NotBlank @Email
        private String email;

        @NotBlank @Size(min=6, max=100)
        private String password;
    }

    @Data
    public static class LoginRequest {
        @NotBlank private String usernameOrEmail;
        @NotBlank private String password;
    }

    @Data @AllArgsConstructor @NoArgsConstructor
    public static class AuthResponse {
        private String  token;
        private String  type = "Bearer";
        private Long    id;
        private String  username;
        private String  email;
        private String  role;
    }
}
