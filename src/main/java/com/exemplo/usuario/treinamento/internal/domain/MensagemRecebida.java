package com.exemplo.usuario.treinamento.internal.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// ids de treinamento.status ja processados (consumidor idempotente)
@Entity
@Table(name = "treinamento_mensagens_recebidas")
public class MensagemRecebida {

    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "recebida_em", nullable = false)
    private Instant recebidaEm;

    protected MensagemRecebida() {
    }

    public MensagemRecebida(String id, Instant recebidaEm) {
        this.id = id;
        this.recebidaEm = recebidaEm;
    }

    public String getId() {
        return id;
    }
}
