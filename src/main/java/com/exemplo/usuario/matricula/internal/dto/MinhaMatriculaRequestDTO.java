package com.exemplo.usuario.matricula.internal.dto;

import jakarta.validation.constraints.NotNull;

// Entrada do POST /api/matriculas/minhas: o usuario vem do JWT, so falta o curso.
public record MinhaMatriculaRequestDTO(
        @NotNull(message = "cursoId e obrigatorio")
        Long cursoId,

        boolean bonus) {
}
