package com.exemplo.usuario.recomendacao.internal.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.exemplo.usuario.recomendacao.internal.service.RagIndisponivelException;
import com.exemplo.usuario.shared.RecursoNaoEncontradoException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

// MockRestServiceServer finge ser o rag-evaluation: nenhuma chamada sai do teste.
class AvaliacaoRagClientTest {

    private static final String URL = "http://rag-evaluation:8000";
    private static final String JOB_ID = "8f1c2a3e-0000-4000-8000-000000000001";

    private MockRestServiceServer servidor;
    private AvaliacaoRagClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        servidor = MockRestServiceServer.bindTo(builder).build();
        client = new AvaliacaoRagClient(builder, URL);
    }

    @Test
    void avaliarMandaOTraceEmSnakeCase() {
        servidor.expect(requestTo(URL + "/experiments/run"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {"trace_id": 7, "question": "pergunta", "answer": "resposta",
                         "contexts": ["contexto"], "reference": ""}"""))
                .andRespond(withStatus(HttpStatus.ACCEPTED).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"id\": \"" + JOB_ID + "\", \"status\": \"running\"}"));

        JobAvaliacao job = client.avaliar(new PedidoAvaliacao(7L, "pergunta", "resposta", List.of("contexto"), ""));

        assertThat(job.id()).isEqualTo(JOB_ID);
        assertThat(job.status()).isEqualTo("running");
        servidor.verify();
    }

    @Test
    void buscarLeOJobConcluidoComAsNotas() {
        servidor.expect(requestTo(URL + "/experiments/" + JOB_ID))
                .andRespond(withSuccess("""
                        {"id": "%s", "status": "completed", "trace_id": 7,
                         "metrics_requested": ["faithfulness", "answer_relevancy"],
                         "reference_supplied": false,
                         "scores": {"faithfulness": 0.9, "answer_relevancy": null},
                         "created_at": "2026-11-30T10:00:00+00:00",
                         "finished_at": "2026-11-30T10:00:20+00:00"}""".formatted(JOB_ID),
                        MediaType.APPLICATION_JSON));

        JobAvaliacao job = client.buscar(JOB_ID);

        assertThat(job.traceId()).isEqualTo(7L);
        assertThat(job.metricasPedidas()).containsExactly("faithfulness", "answer_relevancy");
        assertThat(job.comReferencia()).isFalse();
        assertThat(job.notas()).containsEntry("faithfulness", 0.9).containsEntry("answer_relevancy", null);
        assertThat(job.finalizadoEm()).isEqualTo("2026-11-30T10:00:20+00:00");
    }

    @Test
    void listarDevolveOsJobs() {
        servidor.expect(requestTo(URL + "/experiments"))
                .andRespond(withSuccess("[{\"id\": \"a\", \"status\": \"failed\", \"error\": \"x\"}]",
                        MediaType.APPLICATION_JSON));

        List<JobAvaliacao> jobs = client.listar();

        assertThat(jobs).extracting(JobAvaliacao::status).containsExactly("failed");
        assertThat(jobs).extracting(JobAvaliacao::erro).containsExactly("x");
    }

    @Test
    void jobInexistenteViraRecursoNaoEncontrado() {
        servidor.expect(requestTo(URL + "/experiments/" + JOB_ID)).andRespond(withResourceNotFound());

        assertThatThrownBy(() -> client.buscar(JOB_ID)).isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void servicoComErroViraRagIndisponivel() {
        servidor.expect(requestTo(URL + "/experiments")).andRespond(withServerError());

        assertThatThrownBy(() -> client.listar()).isInstanceOf(RagIndisponivelException.class);
    }
}
