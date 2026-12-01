package com.exemplo.usuario.classificacao.internal;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.List;

import com.exemplo.usuario.classificacao.ClassificacaoRecusadaException;
import com.exemplo.usuario.classificacao.RespostaAvaliacao;
import com.exemplo.usuario.classificacao.ResultadoClassificacao;
import com.github.tomakehurst.wiremock.WireMockServer;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// WireMock no lugar do ml-service (contracts/ml-api.yaml).
class MlClassificacaoHttpClientTest {

    private static final Duration TIMEOUT = Duration.ofMillis(1500);

    private static final List<RespostaAvaliacao> RESPOSTAS = List.of(
            new RespostaAvaliacao("java", 4), new RespostaAvaliacao("sql", 2));

    private WireMockServer ml;
    private CircuitBreaker circuitBreaker;
    private MlClassificacaoHttpClient client;

    @BeforeEach
    void setUp() {
        ml = new WireMockServer(options().dynamicPort());
        ml.start();
        // janela pequena pra abrir rapido no teste; a de verdade esta no application.properties
        circuitBreaker = CircuitBreaker.of("ml-teste", CircuitBreakerConfig.custom()
                .slidingWindowSize(3)
                .minimumNumberOfCalls(3)
                .failureRateThreshold(50)
                .waitDurationInOpenState(Duration.ofMinutes(1))
                .ignoreExceptions(ClassificacaoRecusadaException.class)
                .build());
        client = new MlClassificacaoHttpClient(
                MlClassificacaoConfig.restClient(ml.baseUrl(), TIMEOUT, Duration.ofMillis(500)), circuitBreaker);
    }

    @AfterEach
    void tearDown() {
        ml.stop();
    }

    private void mlResponde(int status, String corpo) {
        ml.stubFor(post(urlEqualTo("/classificacoes")).willReturn(aResponse()
                .withStatus(status)
                .withHeader("Content-Type", "application/json")
                .withBody(corpo)));
    }

    @Test
    void devolveAClassificacaoDoMl() {
        mlResponde(200, """
                {"nivel":"INTERMEDIARIO","confianca":0.87,"modeloVersao":"v3"}""");

        ResultadoClassificacao resultado = client.classificar(42L, RESPOSTAS);

        assertThat(resultado.disponivel()).isTrue();
        assertThat(resultado.nivel()).isEqualTo("INTERMEDIARIO");
        assertThat(resultado.confianca()).isEqualTo(0.87);
        assertThat(resultado.modeloVersao()).isEqualTo("v3");
        // corpo no formato do contrato
        ml.verify(postRequestedFor(urlEqualTo("/classificacoes")).withRequestBody(equalToJson("""
                {"colaboradorId":42,"respostas":[{"competencia":"java","valor":4},{"competencia":"sql","valor":2}]}""")));
    }

    @Test
    void mlLentoCaiNoFallbackDepoisDoTimeout() {
        ml.stubFor(post(urlEqualTo("/classificacoes")).willReturn(aResponse()
                .withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"nivel\":\"AVANCADO\",\"confianca\":0.9,\"modeloVersao\":\"v3\"}")
                .withFixedDelay(4000)));

        long inicio = System.nanoTime();
        ResultadoClassificacao resultado = client.classificar(42L, RESPOSTAS);
        long ms = (System.nanoTime() - inicio) / 1_000_000;

        assertThat(resultado.disponivel()).isFalse();
        assertThat(resultado.nivel()).isNull();
        // nao esperou os 4s do ml, parou no timeout de 1,5s
        assertThat(ms).isBetween(1400L, 3000L);
    }

    @Test
    void mlComErro503CaiNoFallback() {
        mlResponde(503, "{\"erro\":\"Modelo nao carregado\"}");

        ResultadoClassificacao resultado = client.classificar(42L, RESPOSTAS);

        assertThat(resultado.disponivel()).isFalse();
        assertThat(resultado.motivo()).contains("503");
    }

    @Test
    void mlForaDoArCaiNoFallback() {
        ml.stop();

        ResultadoClassificacao resultado = client.classificar(42L, RESPOSTAS);

        assertThat(resultado.disponivel()).isFalse();
    }

    @Test
    void depoisDeVariasFalhasOCircuitoAbreENemChamaOMl() {
        mlResponde(503, "{\"erro\":\"fora\"}");

        for (int i = 0; i < 3; i++) {
            client.classificar(42L, RESPOSTAS);
        }
        assertThat(circuitBreaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);

        ResultadoClassificacao resultado = client.classificar(42L, RESPOSTAS);

        assertThat(resultado.disponivel()).isFalse();
        assertThat(resultado.motivo()).contains("circuito aberto");
        // a 4a chamada nem saiu do core
        ml.verify(3, postRequestedFor(urlEqualTo("/classificacoes")));
    }

    @Test
    void pedidoInvalidoLancaExcecaoENaoAbreOCircuito() {
        mlResponde(400, "{\"erro\":\"respostas.0.valor: Input should be less than or equal to 5\"}");
        List<RespostaAvaliacao> invalidas = List.of(new RespostaAvaliacao("java", 9));

        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> client.classificar(42L, invalidas))
                    .isInstanceOf(ClassificacaoRecusadaException.class)
                    .hasMessageContaining("400");
        }

        assertThat(circuitBreaker.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
    }

    @Test
    void respostaSemNivelContaComoFalha() {
        mlResponde(200, "{}");

        ResultadoClassificacao resultado = client.classificar(42L, RESPOSTAS);

        assertThat(resultado.disponivel()).isFalse();
    }
}
