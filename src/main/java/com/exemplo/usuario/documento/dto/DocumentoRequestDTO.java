package com.exemplo.usuario.documento.dto;

import com.exemplo.usuario.documento.TipoDocumento;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

// DTO de entrada para cadastrar/alterar documento.
public class DocumentoRequestDTO {

    @NotBlank(message = "Titulo e obrigatorio")
    private String titulo;

    @NotBlank(message = "Conteudo e obrigatorio")
    private String conteudo;

    @NotNull(message = "Tipo e obrigatorio")
    private TipoDocumento tipo;

    // Opcional: null = documento geral (nao ligado a um curso).
    private Long cursoId;

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getConteudo() { return conteudo; }
    public void setConteudo(String conteudo) { this.conteudo = conteudo; }

    public TipoDocumento getTipo() { return tipo; }
    public void setTipo(TipoDocumento tipo) { this.tipo = tipo; }

    public Long getCursoId() { return cursoId; }
    public void setCursoId(Long cursoId) { this.cursoId = cursoId; }
}
