package com.exemplo.usuario.agente;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

import com.exemplo.usuario.shared.outbox.MensagemOutbox;
import com.exemplo.usuario.shared.outbox.MensagemOutboxRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

// Fluxo do agente ponta a ponta no H2 (sem RabbitMQ): consentimento -> tarefa ->
// token na mensagem do outbox -> agente chama a ferramenta. Inclui o RNF03:
// agente sem consentimento valido recebe 403 e a tentativa fica na auditoria.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("h2")
class AgenteIntegracaoTest {

    private static final String LEMBRETES = "ferramentas:lembretes:escrever";

    @Autowired
    private TestRestTemplate rest;

    @Autowired
    private MensagemOutboxRepository outbox;

    @Autowired
    private ObjectMapper json;

    private TestRestTemplate admin() {
        return rest.withBasicAuth("admin", "123456");
    }

    // cada teste usa um colaborador diferente (o H2 e compartilhado entre os testes)
    private long novoColaborador() {
        return ThreadLocalRandom.current().nextLong(100_000, 1_000_000_000);
    }

    @SuppressWarnings("unchecked")
    private String consentir(long colaborador, String... escopos) {
        ResponseEntity<Map> r = admin().postForEntity("/api/consentimentos",
                Map.of("colaboradorId", colaborador, "escopos", List.of(escopos), "validadeDias", 30), Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return (String) r.getBody().get("id");
    }

    // cria a tarefa e pega o token que foi pra mensagem tarefa.agente (como o agente receberia)
    private JsonNode criarTarefa(long colaborador, String consentimentoId) throws Exception {
        ResponseEntity<Map> r = admin().postForEntity("/api/agentes/tarefas",
                Map.of("colaboradorId", colaborador, "tipo", "ACOMPANHAMENTO", "consentimentoId", consentimentoId),
                Map.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        long tarefaId = ((Number) r.getBody().get("id")).longValue();

        for (MensagemOutbox m : outbox.findAll()) {
            if (m.getFila().equals("tarefa.agente")) {
                JsonNode msg = json.readTree(m.getPayload());
                if (msg.get("tarefaId").asLong() == tarefaId) {
                    return msg;
                }
            }
        }
        throw new AssertionError("mensagem tarefa.agente nao foi pro outbox");
    }

    private ResponseEntity<String> criarLembrete(String token, long colaborador) {
        HttpHeaders headers = new HttpHeaders();
        if (token != null) {
            headers.setBearerAuth(token);
        }
        Map<String, Object> corpo = Map.of(
                "mensagem", "Retomar o curso de SQL",
                "agendadoPara", Instant.now().plus(2, ChronoUnit.DAYS).toString());
        return rest.exchange("/ferramentas/colaboradores/" + colaborador + "/lembretes",
                HttpMethod.POST, new HttpEntity<>(corpo, headers), String.class);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> auditoria(long colaborador) {
        return admin().getForObject("/api/agentes/auditoria?colaboradorId=" + colaborador, List.class);
    }

    @Test
    void agenteComConsentimentoCriaLembreteEFicaNaAuditoria() throws Exception {
        long colaborador = novoColaborador();
        String token = criarTarefa(colaborador, consentir(colaborador, LEMBRETES)).get("token").asText();

        ResponseEntity<String> r = criarLembrete(token, colaborador);

        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(json.readTree(r.getBody()).get("mensagem").asText()).isEqualTo("Retomar o curso de SQL");
        assertThat(auditoria(colaborador)).singleElement()
                .satisfies(a -> {
                    assertThat(a).containsEntry("permitido", true).containsEntry("acao", "criar_lembrete");
                    assertThat((String) a.get("agente")).startsWith("agente-tarefa-");
                });
    }

    @Test
    void consentimentoRevogadoDa403NaHora() throws Exception {
        long colaborador = novoColaborador();
        String consentimento = consentir(colaborador, LEMBRETES);
        String token = criarTarefa(colaborador, consentimento).get("token").asText();

        admin().delete("/api/consentimentos/" + consentimento);
        ResponseEntity<String> r = criarLembrete(token, colaborador);

        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(r.getBody()).contains("consentimento revogado");
        assertThat(auditoria(colaborador)).singleElement()
                .satisfies(a -> assertThat(a).containsEntry("permitido", false)
                        .containsEntry("motivo", "consentimento revogado"));
    }

    @Test
    void semConsentimentoParaAFerramentaDa403() throws Exception {
        long colaborador = novoColaborador();
        // so consentiu ler o perfil, entao o token nem tem o escopo de lembretes
        String token = criarTarefa(colaborador, consentir(colaborador, "ferramentas:perfil:ler")).get("token").asText();

        ResponseEntity<String> r = criarLembrete(token, colaborador);

        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(r.getBody()).contains("token sem o escopo ferramentas:lembretes:escrever");
    }

    @Test
    void tokenDeUmColaboradorNaoServeParaOutro() throws Exception {
        long colaborador = novoColaborador();
        long outro = novoColaborador();
        String token = criarTarefa(colaborador, consentir(colaborador, LEMBRETES)).get("token").asText();

        ResponseEntity<String> r = criarLembrete(token, outro);

        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(auditoria(outro)).singleElement()
                .satisfies(a -> assertThat(a).containsEntry("motivo", "token de outro colaborador"));
    }

    @Test
    void semTokenOuComTokenFalsoDa401() {
        long colaborador = novoColaborador();

        assertThat(criarLembrete(null, colaborador).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(criarLembrete("eyJhbGciOiJIUzI1NiJ9.e30.falso", colaborador).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        // login de pessoa (HTTP Basic) nao abre as ferramentas
        ResponseEntity<String> comBasic = admin().postForEntity(
                "/ferramentas/colaboradores/" + colaborador + "/lembretes", Map.of(), String.class);
        assertThat(comBasic.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void naoCriaTarefaComConsentimentoRevogadoOuDeOutroColaborador() {
        long colaborador = novoColaborador();
        String consentimento = consentir(colaborador, LEMBRETES);

        ResponseEntity<String> outro = admin().postForEntity("/api/agentes/tarefas",
                Map.of("colaboradorId", novoColaborador(), "tipo", "ORIENTACAO", "consentimentoId", consentimento),
                String.class);
        assertThat(outro.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        admin().delete("/api/consentimentos/" + consentimento);
        ResponseEntity<String> revogado = admin().postForEntity("/api/agentes/tarefas",
                Map.of("colaboradorId", colaborador, "tipo", "ORIENTACAO", "consentimentoId", consentimento),
                String.class);
        assertThat(revogado.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void mensagemTarefaAgenteTemOsCamposDoContrato() throws Exception {
        long colaborador = novoColaborador();
        JsonNode msg = criarTarefa(colaborador, consentir(colaborador, LEMBRETES));

        JsonNode schema = json.readTree(Path.of("contracts/mensagens/tarefa.agente.schema.json").toFile());
        Set<String> obrigatorios = new HashSet<>();
        schema.get("required").forEach(c -> obrigatorios.add(c.asText()));
        Set<String> enviados = new HashSet<>();
        msg.fieldNames().forEachRemaining(enviados::add);

        assertThat(enviados).isEqualTo(obrigatorios);
        assertThat(msg.get("colaboradorId").asLong()).isEqualTo(colaborador);
        assertThat(msg.get("tipo").asText()).isEqualTo("ACOMPANHAMENTO");
    }
}
