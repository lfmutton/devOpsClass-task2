package com.exemplo.usuario.recomendacao.internal.client;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

// O JSON que o core devolve para o front: camelCase e sem campos vazios.
class JobAvaliacaoJsonTest {

    private final ObjectMapper json = new ObjectMapper();

    @Test
    void devolveEmCamelCase() throws Exception {
        Map<String, Double> notas = new HashMap<>();
        notas.put("faithfulness", 0.5);
        notas.put("answer_relevancy", null);
        var job = new JobAvaliacao("job-1", "completed", 1L, List.of("faithfulness", "answer_relevancy"),
                false, notas, null, "2026-11-30T22:22:17Z", "2026-11-30T22:22:25Z");

        String saida = json.writeValueAsString(job);

        assertThat(saida).contains("\"traceId\":1", "\"metricasPedidas\"", "\"comReferencia\":false",
                "\"notas\"", "\"criadoEm\"", "\"finalizadoEm\"");
        assertThat(saida).doesNotContain("trace_id", "scores", "created_at");
    }

    @Test
    void escondeOsCamposVaziosLogoAposO202() throws Exception {
        var job = new JobAvaliacao("job-1", "running", null, null, null, null, null, null, null);

        assertThat(json.writeValueAsString(job)).isEqualTo("{\"id\":\"job-1\",\"status\":\"running\"}");
    }

    @Test
    void notaNaoCalculadaContinuaAparecendoComoNull() throws Exception {
        Map<String, Double> notas = new HashMap<>();
        notas.put("answer_relevancy", null);
        var job = new JobAvaliacao("job-1", "completed", null, null, null, notas, null, null, null);

        assertThat(json.writeValueAsString(job)).contains("\"notas\":{\"answer_relevancy\":null}");
    }

    @Test
    void leOJsonDoPythonEmSnakeCase() throws Exception {
        var job = json.readValue("""
                {"id": "job-1", "status": "failed", "trace_id": 3, "error": "RuntimeError: x",
                 "reference_supplied": true, "finished_at": "2026-11-30T22:22:25Z"}""", JobAvaliacao.class);

        assertThat(job.traceId()).isEqualTo(3L);
        assertThat(job.erro()).isEqualTo("RuntimeError: x");
        assertThat(job.comReferencia()).isTrue();
        assertThat(job.finalizadoEm()).isEqualTo("2026-11-30T22:22:25Z");
    }
}
