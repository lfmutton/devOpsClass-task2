package com.exemplo.usuario.shared.outbox;

import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

// Guarda a mensagem pra ser publicada depois do commit (OutboxPublisher).
// Tem que ser chamado dentro da transacao do caso de uso (MANDATORY): ou grava
// os dados e a mensagem juntos, ou nada.
@Component
@EnableScheduling
public class Outbox {

    private final MensagemOutboxRepository repository;
    private final ObjectMapper json;

    public Outbox(MensagemOutboxRepository repository, ObjectMapper json) {
        this.repository = repository;
        this.json = json;
    }

    // id = id da mensagem (o consumidor usa pra idempotencia); mensagem vira JSON
    @Transactional(propagation = Propagation.MANDATORY)
    public void registrar(UUID id, String fila, Object mensagem) {
        repository.save(new MensagemOutbox(id, fila, paraJson(mensagem), Instant.now()));
    }

    private String paraJson(Object mensagem) {
        try {
            return json.writeValueAsString(mensagem);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("nao deu pra gerar o json da mensagem", e);
        }
    }
}
