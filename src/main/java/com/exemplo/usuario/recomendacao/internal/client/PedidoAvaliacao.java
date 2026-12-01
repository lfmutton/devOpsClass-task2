package com.exemplo.usuario.recomendacao.internal.client;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

// Corpo do POST /experiments/run do rag-evaluation (Python usa snake_case).
// Leva so o trace: pergunta, contextos e resposta. Nenhum dado do colaborador (RNF03).
public record PedidoAvaliacao(
        @JsonProperty("trace_id") Long traceId,
        String question,
        String answer,
        List<String> contexts,
        String reference) {
}
