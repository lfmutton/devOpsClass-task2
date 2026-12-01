package com.exemplo.usuario.documento.dto;

import com.exemplo.usuario.documento.TipoDocumento;

import java.time.Instant;

// DTO de saida. Nao traz o conteudo: o texto completo e lido em GET /api/documentos/{id}/conteudo.
public record DocumentoResponseDTO(Long id, String titulo, TipoDocumento tipo, Long cursoId, Instant atualizadoEm) {
}
