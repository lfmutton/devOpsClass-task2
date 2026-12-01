package com.exemplo.usuario.colaborador.internal.autenticacao;

import jakarta.validation.constraints.NotBlank;

// Entrada do POST /api/auth/login.
public record LoginRequestDTO(
        @NotBlank(message = "E-mail e obrigatorio")
        String email,

        @NotBlank(message = "Senha e obrigatoria")
        String senha) {
}
