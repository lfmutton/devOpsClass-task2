package com.exemplo.usuario.agente.internal.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// Uma linha por chamada de ferramenta, permitida ou negada (RNF03).
@Entity
@Table(name = "auditoria_agente")
public class RegistroAuditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Instant momento;

    @Column(nullable = false)
    private String agente;

    @Column(name = "colaborador_id")
    private Long colaboradorId;

    @Column(name = "consentimento_id")
    private String consentimentoId;

    @Column(nullable = false, length = 100)
    private String acao;

    @Column(nullable = false)
    private boolean permitido;

    @Column(length = 300)
    private String motivo;

    protected RegistroAuditoria() {
    }

    public RegistroAuditoria(Instant momento, String agente, Long colaboradorId, String consentimentoId,
                             String acao, boolean permitido, String motivo) {
        this.momento = momento;
        this.agente = agente;
        this.colaboradorId = colaboradorId;
        this.consentimentoId = consentimentoId;
        this.acao = acao;
        this.permitido = permitido;
        this.motivo = motivo;
    }

    public Long getId() {
        return id;
    }

    public Instant getMomento() {
        return momento;
    }

    public String getAgente() {
        return agente;
    }

    public Long getColaboradorId() {
        return colaboradorId;
    }

    public String getConsentimentoId() {
        return consentimentoId;
    }

    public String getAcao() {
        return acao;
    }

    public boolean isPermitido() {
        return permitido;
    }

    public String getMotivo() {
        return motivo;
    }
}
