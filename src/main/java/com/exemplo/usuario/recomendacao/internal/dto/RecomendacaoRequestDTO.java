package com.exemplo.usuario.recomendacao.internal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record RecomendacaoRequestDTO(
        Long colaboradorId,
        @NotBlank String nivel,
        @NotEmpty List<String> competencias) {
}