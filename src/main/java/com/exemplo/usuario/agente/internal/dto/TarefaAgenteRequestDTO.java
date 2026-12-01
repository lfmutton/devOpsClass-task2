package com.exemplo.usuario.agente.internal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

// tipo: ORIENTACAO ou ACOMPANHAMENTO
public record TarefaAgenteRequestDTO(
        @NotNull(message = "colaboradorId e obrigatorio") Long colaboradorId,
        @NotBlank(message = "tipo e obrigatorio") String tipo,
        @NotBlank(message = "consentimentoId e obrigatorio") String consentimentoId) {
}
