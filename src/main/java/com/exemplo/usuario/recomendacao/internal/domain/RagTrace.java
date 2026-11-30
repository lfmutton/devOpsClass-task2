package com.exemplo.usuario.recomendacao.internal.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

// Registro de uma recomendacao do RAG: o que foi perguntado, o que a busca trouxe e o que o Gemini respondeu.
// E a evidencia usada pelo servico de avaliacao (RAGAS).
// RNF03: nao guarda o colaboradorId nem dados pessoais.
@Entity
@Table(name = "rag_traces")
public class RagTrace {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String pergunta;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private List<String> contextos;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String resposta;

    @Column(nullable = false)
    private Instant criadoEm;

    protected RagTrace() {
        // exigido pelo JPA
    }

    public RagTrace(String pergunta, List<String> contextos, String resposta) {
        this.pergunta = pergunta;
        this.contextos = List.copyOf(contextos);
        this.resposta = resposta;
        this.criadoEm = Instant.now();
    }

    public Long getId() { return id; }
    public String getPergunta() { return pergunta; }
    public List<String> getContextos() { return contextos; }
    public String getResposta() { return resposta; }
    public Instant getCriadoEm() { return criadoEm; }
}