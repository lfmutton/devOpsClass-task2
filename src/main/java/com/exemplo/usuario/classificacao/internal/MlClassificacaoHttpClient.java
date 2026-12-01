package com.exemplo.usuario.classificacao.internal;

import java.util.List;

import com.exemplo.usuario.classificacao.ClassificacaoClient;
import com.exemplo.usuario.classificacao.ClassificacaoRecusadaException;
import com.exemplo.usuario.classificacao.RespostaAvaliacao;
import com.exemplo.usuario.classificacao.ResultadoClassificacao;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

// POST /classificacoes no ml-service. O timeout esta no RestClient (MlClassificacaoConfig);
// timeout, 5xx e conexao recusada contam como falha pro circuit breaker e caem no fallback.
public class MlClassificacaoHttpClient implements ClassificacaoClient {

    private static final Logger log = LoggerFactory.getLogger(MlClassificacaoHttpClient.class);

    private final RestClient http;
    private final CircuitBreaker circuitBreaker;

    public MlClassificacaoHttpClient(RestClient http, CircuitBreaker circuitBreaker) {
        this.http = http;
        this.circuitBreaker = circuitBreaker;
    }

    @Override
    public ResultadoClassificacao classificar(Long colaboradorId, List<RespostaAvaliacao> respostas) {
        try {
            return circuitBreaker.executeSupplier(() -> chamarMl(colaboradorId, respostas));
        } catch (ClassificacaoRecusadaException e) {
            throw e;
        } catch (CallNotPermittedException e) {
            return fallback("circuito aberto: o ml falhou varias vezes seguidas");
        } catch (RuntimeException e) {
            return fallback("ml indisponivel: " + causaRaiz(e));
        }
    }

    // ex.: "ConnectException" em vez de "I/O error on POST request ...: null"
    private static String causaRaiz(Throwable e) {
        Throwable raiz = e;
        while (raiz.getCause() != null && raiz.getCause() != raiz) {
            raiz = raiz.getCause();
        }
        String nome = raiz.getClass().getSimpleName();
        return raiz.getMessage() == null ? nome : nome + " - " + raiz.getMessage();
    }

    private ResultadoClassificacao chamarMl(Long colaboradorId, List<RespostaAvaliacao> respostas) {
        MlClassificacaoResponse resposta;
        try {
            resposta = http.post()
                    .uri("/classificacoes")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new MlClassificacaoRequest(colaboradorId, respostas))
                    .retrieve()
                    .body(MlClassificacaoResponse.class);
        } catch (HttpClientErrorException e) {
            throw new ClassificacaoRecusadaException(
                    "ml recusou o pedido (" + e.getStatusCode().value() + "): " + e.getResponseBodyAsString());
        }
        if (resposta == null || resposta.nivel() == null) {
            throw new IllegalStateException("resposta do ml sem nivel");
        }
        return ResultadoClassificacao.classificado(resposta.nivel(), resposta.confianca(), resposta.modeloVersao());
    }

    private ResultadoClassificacao fallback(String motivo) {
        log.warn("classificacao indisponivel, usando fallback: {}", motivo);
        return ResultadoClassificacao.indisponivel(motivo);
    }

    // formato de contracts/ml-api.yaml
    record MlClassificacaoRequest(Long colaboradorId, List<RespostaAvaliacao> respostas) {
    }

    record MlClassificacaoResponse(String nivel, Double confianca, String modeloVersao) {
    }
}
