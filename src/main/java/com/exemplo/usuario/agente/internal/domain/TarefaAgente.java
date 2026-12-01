package com.exemplo.usuario.agente.internal.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tarefas_agente")
public class TarefaAgente {

    public enum Tipo {
        ORIENTACAO,
        ACOMPANHAMENTO
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "colaborador_id", nullable = false)
    private Long colaboradorId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Tipo tipo;

    @Column(name = "consentimento_id", nullable = false)
    private UUID consentimentoId;

    @Column(name = "criada_em", nullable = false)
    private Instant criadaEm;

    protected TarefaAgente() {
    }

    public TarefaAgente(Long colaboradorId, Tipo tipo, UUID consentimentoId, Instant agora) {
        this.colaboradorId = colaboradorId;
        this.tipo = tipo;
        this.consentimentoId = consentimentoId;
        this.criadaEm = agora;
    }

    public Long getId() {
        return id;
    }

    public Long getColaboradorId() {
        return colaboradorId;
    }

    public Tipo getTipo() {
        return tipo;
    }

    public UUID getConsentimentoId() {
        return consentimentoId;
    }

    public Instant getCriadaEm() {
        return criadaEm;
    }
}
