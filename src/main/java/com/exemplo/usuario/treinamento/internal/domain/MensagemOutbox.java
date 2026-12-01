package com.exemplo.usuario.treinamento.internal.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// Transactional outbox: a mensagem e gravada na mesma transacao da solicitacao
// e so depois vai pro RabbitMQ (OutboxPublisher). Se o broker estiver fora,
// fica aqui ate conseguir enviar.
@Entity
@Table(name = "treinamento_outbox")
public class MensagemOutbox {

    // e tambem o "id" da mensagem que o ml usa pra idempotencia
    @Id
    private UUID id;

    @Column(nullable = false)
    private String fila;

    @Column(nullable = false, length = 4000)
    private String payload;

    @Column(name = "criada_em", nullable = false)
    private Instant criadaEm;

    @Column(name = "enviada_em")
    private Instant enviadaEm;

    @Column(nullable = false)
    private int tentativas;

    @Column(name = "ultimo_erro", length = 500)
    private String ultimoErro;

    protected MensagemOutbox() {
    }

    public MensagemOutbox(UUID id, String fila, String payload, Instant criadaEm) {
        this.id = id;
        this.fila = fila;
        this.payload = payload;
        this.criadaEm = criadaEm;
    }

    public void marcarEnviada(Instant agora) {
        this.enviadaEm = agora;
        this.tentativas++;
        this.ultimoErro = null;
    }

    public void registrarFalha(String erro) {
        this.tentativas++;
        this.ultimoErro = erro != null && erro.length() > 500 ? erro.substring(0, 500) : erro;
    }

    public boolean enviada() {
        return enviadaEm != null;
    }

    public UUID getId() {
        return id;
    }

    public String getFila() {
        return fila;
    }

    public String getPayload() {
        return payload;
    }

    public int getTentativas() {
        return tentativas;
    }

    public String getUltimoErro() {
        return ultimoErro;
    }
}
