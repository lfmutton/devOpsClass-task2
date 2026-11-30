package com.exemplo.usuario.documento.internal.domain;

import com.exemplo.usuario.documento.TipoDocumento;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

// Camada: DOMINIO (privado do modulo documento).
// Em vez de @ManyToOne com Curso, guarda apenas o cursoId: o modulo nao depende da entidade Curso.
@Entity
@Table(name = "documentos")
public class Documento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String titulo;

    // TEXT: texto completo do documento (sem o limite de 1000 caracteres da descricao do curso).
    @Column(nullable = false, columnDefinition = "TEXT")
    private String conteudo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoDocumento tipo;

    @Column(name = "curso_id")
    private Long cursoId;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    protected Documento() {
    }

    public Documento(String titulo, String conteudo, TipoDocumento tipo, Long cursoId) {
        alterar(titulo, conteudo, tipo, cursoId);
    }

    // Metodo de dominio: valida e atualiza os dados, renovando atualizadoEm.
    public void alterar(String titulo, String conteudo, TipoDocumento tipo, Long cursoId) {
        if (titulo == null || titulo.isBlank()) {
            throw new IllegalArgumentException("Titulo e obrigatorio");
        }
        if (conteudo == null || conteudo.isBlank()) {
            throw new IllegalArgumentException("Conteudo e obrigatorio");
        }
        if (tipo == null) {
            throw new IllegalArgumentException("Tipo e obrigatorio");
        }
        this.titulo = titulo.trim();
        this.conteudo = conteudo;
        this.tipo = tipo;
        this.cursoId = cursoId;
        this.atualizadoEm = Instant.now();
    }

    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getConteudo() { return conteudo; }
    public TipoDocumento getTipo() { return tipo; }
    public Long getCursoId() { return cursoId; }
    public Instant getAtualizadoEm() { return atualizadoEm; }
}
