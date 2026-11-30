package com.exemplo.usuario.documento;

// Evento de dominio publicado quando um documento e criado ou alterado.
// O publicador de mensagens (internal) reage a ele depois do commit e envia para a fila.
public record DocumentoPublicadoEvent(Long documentoId, String titulo, Long cursoId) {
}
