package com.exemplo.usuario.recomendacao.internal.domain;

import com.exemplo.usuario.recomendacao.internal.dto.AvaliacaoRagDTO;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

// Avaliacao RAGAS de um trace. O core e a fonte da verdade: grava PENDENTE ao pedir e
// atualiza com o que chega na fila avaliacao.status (mesmo padrao do treinamento).
// Sem getters de proposito: a entidade vira DTO sozinha (complexidade <= 7 por classe).
@Entity
@Table(name = "avaliacoes_rag")
public class AvaliacaoRag {

    @Id
    private UUID id;

    @Column(name = "trace_id", nullable = false)
    private Long traceId;

    // vazia = sem resposta de referencia (so faithfulness e answer_relevancy)
    @Column(nullable = false, columnDefinition = "TEXT")
    private String referencia;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusAvaliacao status = StatusAvaliacao.PENDENTE;

    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Double> notas;

    @Column(length = 1000)
    private String erro;

    @Column(name = "solicitada_em", nullable = false)
    private Instant solicitadaEm;

    @Column(name = "atualizada_em", nullable = false)
    private Instant atualizadaEm;

    protected AvaliacaoRag() {
        // exigido pelo JPA
    }

    public AvaliacaoRag(UUID id, Long traceId, String referencia, Instant agora) {
        this.id = id;
        this.traceId = traceId;
        this.referencia = referencia;
        this.solicitadaEm = agora;
        this.atualizadaEm = agora;
    }

    // devolve false quando a mensagem e velha/repetida e foi ignorada
    // (o erro ja chega cortado em 1000 caracteres pelo listener)
    public boolean atualizar(StatusAvaliacao novo, Map<String, Double> notas, String erro, Instant agora) {
        if (!status.podeIrPara(novo)) {
            return false;
        }
        this.status = novo;
        if (novo == StatusAvaliacao.CONCLUIDA) {
            this.notas = notas;
        }
        if (novo == StatusAvaliacao.FALHOU) {
            this.erro = erro;
        }
        this.atualizadaEm = agora;
        return true;
    }

    public AvaliacaoRagDTO paraDTO() {
        return AvaliacaoRagDTO.de(id.toString(), traceId, status, referencia, notas, erro, solicitadaEm,
                atualizadaEm);
    }
}
