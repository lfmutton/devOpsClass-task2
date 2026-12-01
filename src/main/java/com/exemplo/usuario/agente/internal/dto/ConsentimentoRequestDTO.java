package com.exemplo.usuario.agente.internal.dto;

import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

// escopos: valores de core-ferramentas.yaml, ex.: ["ferramentas:lembretes:escrever"]
public record ConsentimentoRequestDTO(
        @NotNull(message = "colaboradorId e obrigatorio") Long colaboradorId,
        @NotEmpty(message = "informe ao menos um escopo") List<String> escopos,
        @Min(value = 1, message = "validade minima de 1 dia")
        @Max(value = 365, message = "validade maxima de 365 dias") Integer validadeDias) {
}
