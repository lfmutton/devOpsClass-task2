package com.exemplo.usuario.recomendacao.internal.dto;

// Pedido de avaliacao de um trace. referencia (resposta esperada) e opcional:
// com ela o RAGAS tambem calcula context_precision e context_recall.
public record AvaliacaoRequestDTO(String referencia) {
}
