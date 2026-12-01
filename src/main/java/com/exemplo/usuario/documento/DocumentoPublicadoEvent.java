package com.exemplo.usuario.documento;

// Evento de dominio publicado quando um documento e criado ou alterado.
// E um evento interno: o RAG (modulo recomendacao) escuta para indexar o documento.
public record DocumentoPublicadoEvent(Long documentoId, String titulo, Long cursoId) {
}
