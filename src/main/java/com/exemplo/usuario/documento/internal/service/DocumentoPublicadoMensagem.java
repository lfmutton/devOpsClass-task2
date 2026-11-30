package com.exemplo.usuario.documento.internal.service;

// Corpo da mensagem enviada a fila documento.publicado.
public record DocumentoPublicadoMensagem(String id, Long documentoId, String url, String titulo, Long cursoId) {
}
