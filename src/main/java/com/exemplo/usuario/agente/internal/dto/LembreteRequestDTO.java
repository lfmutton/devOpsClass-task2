package com.exemplo.usuario.agente.internal.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// LembreteRequest de core-ferramentas.yaml
public record LembreteRequestDTO(
        @NotBlank(message = "mensagem e obrigatoria")
        @Size(max = 500, message = "mensagem com no maximo 500 caracteres") String mensagem,
        @NotNull(message = "agendadoPara e obrigatorio") Instant agendadoPara) {
}
