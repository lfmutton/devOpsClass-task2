package com.exemplo.usuario.documento.dto;

import com.exemplo.usuario.documento.TipoDocumento;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

// DTO de entrada para cadastrar/alterar documento.
// cursoId e opcional: null = documento geral (nao ligado a um curso).
public record DocumentoRequestDTO(
        @NotBlank(message = "Titulo e obrigatorio") String titulo,
        @NotBlank(message = "Conteudo e obrigatorio") String conteudo,
        @NotNull(message = "Tipo e obrigatorio") TipoDocumento tipo,
        Long cursoId) {
}
