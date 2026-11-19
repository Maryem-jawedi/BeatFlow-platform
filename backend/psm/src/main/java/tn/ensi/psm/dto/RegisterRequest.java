package tn.ensi.psm.dto;

import jakarta.validation.constraints.*;

public record RegisterRequest(
        @NotBlank String nom,
        @NotBlank String prenom,
        @NotBlank @Email String email,
        String tel,
        @NotBlank @Size(min = 6, message = "6 caractères minimum") String password) {
}