package com.exemplo.usuario.documento.internal.domain;

import com.exemplo.usuario.documento.TipoDocumento;

// Regras de validacao do Documento, separadas da entidade para manter a complexidade baixa.
final class DocumentoValidacao {

    private DocumentoValidacao() {
    }

    static void validar(String titulo, String conteudo, TipoDocumento tipo) {
        if (titulo == null || titulo.isBlank()) {
            throw new IllegalArgumentException("Titulo e obrigatorio");
        }
        if (conteudo == null || conteudo.isBlank()) {
            throw new IllegalArgumentException("Conteudo e obrigatorio");
        }
        if (tipo == null) {
            throw new IllegalArgumentException("Tipo e obrigatorio");
        }
    }
}
