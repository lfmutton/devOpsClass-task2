package com.exemplo.usuario.treinamento.internal.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "solicitacoes_treinamento")
public class SolicitacaoTreinamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "dataset_ref", nullable = false)
    private String datasetRef;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusTreinamento status = StatusTreinamento.PENDENTE;

    @Column(name = "modelo_versao")
    private String modeloVersao;

    @Column(length = 1000)
    private String erro;

    @Column(name = "solicitado_em", nullable = false)
    private Instant solicitadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    protected SolicitacaoTreinamento() {
    }

    public SolicitacaoTreinamento(String datasetRef, Instant agora) {
        if (datasetRef == null || datasetRef.isBlank()) {
            throw new IllegalArgumentException("datasetRef e obrigatorio");
        }
        this.datasetRef = datasetRef.trim();
        this.solicitadoEm = agora;
        this.atualizadoEm = agora;
    }

    // devolve false quando a mensagem e velha/repetida e foi ignorada
    public boolean atualizar(StatusTreinamento novo, String modeloVersao, String erro, Instant agora) {
        if (!status.podeIrPara(novo)) {
            return false;
        }
        this.status = novo;
        if (novo == StatusTreinamento.CONCLUIDO) {
            this.modeloVersao = modeloVersao;
        }
        if (novo == StatusTreinamento.FALHOU) {
            this.erro = erro != null && erro.length() > 1000 ? erro.substring(0, 1000) : erro;
        }
        this.atualizadoEm = agora;
        return true;
    }

    public Long getId() {
        return id;
    }

    public String getDatasetRef() {
        return datasetRef;
    }

    public StatusTreinamento getStatus() {
        return status;
    }

    public String getModeloVersao() {
        return modeloVersao;
    }

    public String getErro() {
        return erro;
    }

    public Instant getSolicitadoEm() {
        return solicitadoEm;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }
}
