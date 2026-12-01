package com.exemplo.usuario.colaborador.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// DTO de entrada para cadastro de colaborador.
// cargo e area sao opcionais; a senha e obrigatoria (login da home).
public record ColaboradorRequestDTO(
        @NotBlank(message = "Nome e obrigatorio")
        @Size(max = 150, message = "Nome muito longo")
        String nome,

        @NotBlank(message = "E-mail e obrigatorio")
        @Email(message = "E-mail invalido")
        String email,

        @Size(max = 100, message = "Cargo muito longo")
        String cargo,

        @Size(max = 100, message = "Area muito longa")
        String area,

        // usada no login da home (JWT); guardada so como hash. 72 e o limite do BCrypt.
        @NotBlank(message = "Senha e obrigatoria")
        @Size(min = 6, max = 72, message = "Senha deve ter de 6 a 72 caracteres")
        String senha) {
}
