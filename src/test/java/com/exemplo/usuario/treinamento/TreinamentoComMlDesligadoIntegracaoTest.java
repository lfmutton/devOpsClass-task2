package com.exemplo.usuario.treinamento;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import com.exemplo.usuario.treinamento.internal.repository.MensagemOutboxRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

// RNF02: sem ml e sem RabbitMQ (no perfil h2 nao tem broker nenhum), a solicitacao
// de treinamento e aceita com 202 e fica guardada no outbox esperando o envio.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("h2")
class TreinamentoComMlDesligadoIntegracaoTest {

    @Autowired
    private TestRestTemplate rest;

    @Autowired
    private MensagemOutboxRepository outbox;

    private TestRestTemplate admin() {
        return rest.withBasicAuth("admin", "123456");
    }

    @Test
    @SuppressWarnings("unchecked")
    void solicitacaoEAceitaMesmoComOMlFora() {
        long pendentesAntes = outbox.countByEnviadaEmIsNull();

        ResponseEntity<Map> resposta = admin().postForEntity(
                "/api/treinamentos", Map.of("datasetRef", "datasets/avaliacoes.csv"), Map.class);

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(resposta.getBody()).containsEntry("status", "PENDENTE");
        Number id = (Number) resposta.getBody().get("id");
        assertThat(resposta.getHeaders().getLocation()).hasPath("/api/treinamentos/" + id);

        assertThat(outbox.countByEnviadaEmIsNull()).isEqualTo(pendentesAntes + 1);

        ResponseEntity<Map> consulta = admin().getForEntity("/api/treinamentos/" + id, Map.class);
        assertThat(consulta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(consulta.getBody()).containsEntry("status", "PENDENTE");
    }

    @Test
    void semDatasetDa400() {
        ResponseEntity<String> resposta = admin().postForEntity("/api/treinamentos", Map.of(), String.class);

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void solicitacaoQueNaoExisteDa404() {
        ResponseEntity<String> resposta = admin().getForEntity("/api/treinamentos/999999", String.class);

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void semLoginDa401() {
        ResponseEntity<String> resposta = rest.postForEntity(
                "/api/treinamentos", Map.of("datasetRef", "x.csv"), String.class);

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
