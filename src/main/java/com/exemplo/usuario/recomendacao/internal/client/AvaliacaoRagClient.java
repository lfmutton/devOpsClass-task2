package com.exemplo.usuario.recomendacao.internal.client;

import com.exemplo.usuario.recomendacao.internal.service.RagIndisponivelException;
import com.exemplo.usuario.shared.RecursoNaoEncontradoException;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

// Camada: CLIENT (interna do modulo recomendacao).
// Conversa por HTTP com o servico Python rag-evaluation (RAGAS com o Gemini como juiz).
@Component
@Profile("postgres")
public class AvaliacaoRagClient {

    private static final ParameterizedTypeReference<JobAvaliacao> JOB = new ParameterizedTypeReference<>() { };
    private static final ParameterizedTypeReference<List<JobAvaliacao>> JOBS =
            new ParameterizedTypeReference<>() { };

    private final RestClient http;

    // O RestClient.Builder vem do Spring Boot (timeouts em spring.http.client.*).
    public AvaliacaoRagClient(RestClient.Builder builder, @Value("${rag.avaliacao.url}") String url) {
        this.http = builder.baseUrl(url).build();
    }

    // Pede a avaliacao. O servico responde 202 na hora e calcula as notas em segundo plano.
    public JobAvaliacao avaliar(PedidoAvaliacao pedido) {
        return chamar(http.post().uri("/experiments/run").body(pedido).retrieve(), JOB);
    }

    public JobAvaliacao buscar(String jobId) {
        return chamar(http.get().uri("/experiments/{id}", jobId).retrieve(), JOB);
    }

    public List<JobAvaliacao> listar() {
        return chamar(http.get().uri("/experiments").retrieve(), JOBS);
    }

    // A chamada HTTP so acontece no body(), por isso os erros sao tratados aqui.
    // 404 e 400 sao erro de quem pediu (job inexistente ou id invalido);
    // o resto (servico fora do ar, 5xx, timeout) vira 503.
    // Sem lambdas de proposito: o JaCoCo conta cada uma na complexidade da classe (max. 7).
    private static <T> T chamar(RestClient.ResponseSpec resposta, ParameterizedTypeReference<T> tipo) {
        try {
            return resposta.body(tipo);
        } catch (HttpClientErrorException.NotFound | HttpClientErrorException.BadRequest e) {
            throw new RecursoNaoEncontradoException("Avaliacao nao encontrada");
        } catch (RestClientException e) {
            throw new RagIndisponivelException("Servico de avaliacao indisponivel", e);
        }
    }
}
