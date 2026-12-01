package com.exemplo.usuario.recomendacao.internal.dto;

import java.util.List;

public record CursoRecomendadoDTO(Long cursoId, String titulo, String motivo, List<FonteDTO> fontes) {
}