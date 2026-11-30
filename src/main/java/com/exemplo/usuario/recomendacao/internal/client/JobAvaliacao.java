package com.exemplo.usuario.recomendacao.internal.client;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;

// Job de avaliacao como o rag-evaluation devolve.
// status: running, completed ou failed. scores so vem quando completed (nota null = RAGAS nao calculou).
public record JobAvaliacao(
        String id,
        String status,
        @JsonProperty("trace_id") Long traceId,
        @JsonProperty("metrics_requested") List<String> metricasPedidas,
        @JsonProperty("reference_supplied") Boolean comReferencia,
        Map<String, Double> scores,
        String error,
        @JsonProperty("created_at") String criadoEm,
        @JsonProperty("finished_at") String finalizadoEm) {
}
