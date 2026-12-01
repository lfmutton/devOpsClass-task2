package com.exemplo.usuario.treinamento.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import com.exemplo.usuario.shared.outbox.MensagemOutbox;
import com.exemplo.usuario.shared.outbox.Outbox;
import com.exemplo.usuario.treinamento.internal.domain.SolicitacaoTreinamento;
import com.exemplo.usuario.treinamento.internal.dto.SolicitacaoTreinamentoResponseDTO;
import com.exemplo.usuario.shared.outbox.MensagemOutboxRepository;
import com.exemplo.usuario.treinamento.internal.repository.SolicitacaoTreinamentoRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class SolicitacaoTreinamentoServiceTest {

    // mesma config do ObjectMapper do Spring Boot (datas em ISO-8601)
    private final ObjectMapper json = JsonMapper.builder()
            .findAndAddModules()
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .build();

    @Mock
    private SolicitacaoTreinamentoRepository solicitacoes;

    @Mock
    private MensagemOutboxRepository outbox;

    @Captor
    private ArgumentCaptor<MensagemOutbox> mensagem;

    private SolicitacaoTreinamentoService service;

    @BeforeEach
    void setUp() {
        service = new SolicitacaoTreinamentoService(solicitacoes, new Outbox(outbox, json));
        when(solicitacoes.save(any())).thenAnswer(inv -> {
            SolicitacaoTreinamento s = inv.getArgument(0);
            ReflectionTestUtils.setField(s, "id", 7L);
            return s;
        });
    }

    @Test
    void gravaASolicitacaoPendenteEAMensagemNoOutbox() throws Exception {
        SolicitacaoTreinamentoResponseDTO resposta = service.solicitar("datasets/avaliacoes.csv");

        assertThat(resposta.id()).isEqualTo(7L);
        assertThat(resposta.status()).isEqualTo("PENDENTE");

        verify(outbox).save(mensagem.capture());
        MensagemOutbox gravada = mensagem.getValue();
        assertThat(gravada.getFila()).isEqualTo("treinamento.solicitado");
        assertThat(gravada.enviada()).isFalse();

        JsonNode payload = json.readTree(gravada.getPayload());
        assertThat(payload.get("id").asText()).isEqualTo(gravada.getId().toString());
        assertThat(payload.get("solicitacaoId").asLong()).isEqualTo(7L);
        assertThat(payload.get("datasetRef").asText()).isEqualTo("datasets/avaliacoes.csv");
        assertThat(payload.get("solicitadoEm").asText()).matches("\\d{4}-\\d{2}-\\d{2}T.*Z");
    }

    // confere contra o JSON Schema do contrato: mesmos campos, nenhum a mais (additionalProperties: false)
    @Test
    void payloadTemExatamenteOsCamposDoContrato() throws Exception {
        service.solicitar("datasets/avaliacoes.csv");
        verify(outbox).save(mensagem.capture());

        JsonNode schema = json.readTree(Path.of("contracts/mensagens/treinamento.solicitado.schema.json").toFile());
        Set<String> obrigatorios = new HashSet<>();
        schema.get("required").forEach(c -> obrigatorios.add(c.asText()));

        Set<String> enviados = new HashSet<>();
        json.readTree(mensagem.getValue().getPayload()).fieldNames().forEachRemaining(enviados::add);

        assertThat(enviados).isEqualTo(obrigatorios);
        assertThat(UUID.fromString(json.readTree(mensagem.getValue().getPayload()).get("id").asText())).isNotNull();
    }
}
