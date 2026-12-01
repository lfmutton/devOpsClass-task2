package com.exemplo.usuario.agente.internal.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// Lembrete de acompanhamento criado por um agente (ferramenta lembretes).
@Entity
@Table(name = "lembretes")
public class Lembrete {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "colaborador_id", nullable = false)
    private Long colaboradorId;

    @Column(nullable = false, length = 500)
    private String mensagem;

    @Column(name = "agendado_para", nullable = false)
    private Instant agendadoPara;

    // "sub" do token, ex.: agente-tarefa-12
    @Column(name = "criado_por", nullable = false)
    private String criadoPor;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    protected Lembrete() {
    }

    public Lembrete(Long colaboradorId, String mensagem, Instant agendadoPara, String criadoPor, Instant agora) {
        this.colaboradorId = colaboradorId;
        this.mensagem = mensagem.trim();
        this.agendadoPara = agendadoPara;
        this.criadoPor = criadoPor;
        this.criadoEm = agora;
    }

    public Long getId() {
        return id;
    }

    public Long getColaboradorId() {
        return colaboradorId;
    }

    public String getMensagem() {
        return mensagem;
    }

    public Instant getAgendadoPara() {
        return agendadoPara;
    }

    public String getCriadoPor() {
        return criadoPor;
    }
}
