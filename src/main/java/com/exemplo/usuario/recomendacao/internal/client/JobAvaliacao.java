package com.exemplo.usuario.recomendacao.internal.client;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import java.util.Map;

// Job de avaliacao do rag-evaluation.
// Le o JSON do Python em snake_case (@JsonAlias) e devolve para o front em camelCase,
// como o resto da API. Campos ainda vazios (ex.: logo apos o 202) nao aparecem.
// status: running, completed ou failed. notas so vem quando completed (nota null = RAGAS nao calculou).
@JsonInclude(JsonInclude.Include.NON_NULL)
public record JobAvaliacao(
        String id,
        String status,
        @JsonAlias("trace_id") Long traceId,
        @JsonAlias("metrics_requested") List<String> metricasPedidas,
        @JsonAlias("reference_supplied") Boolean comReferencia,
        @JsonAlias("scores") Map<String, Double> notas,
        @JsonAlias("error") String erro,
        @JsonAlias("created_at") String criadoEm,
        @JsonAlias("finished_at") String finalizadoEm) {
}
