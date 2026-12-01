package com.exemplo.usuario.documento.internal.controller;

import com.exemplo.usuario.documento.DocumentoService;
import com.exemplo.usuario.documento.dto.DocumentoRequestDTO;
import com.exemplo.usuario.documento.dto.DocumentoResponseDTO;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Camada: CONTROLLER (interna do modulo documento).
@RestController
@RequestMapping("/api/documentos")
@Tag(name = "Documentos")
public class DocumentoRestController {

    private final DocumentoService service;

    public DocumentoRestController(DocumentoService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Listar documentos")
    public List<DocumentoResponseDTO> listar() {
        return service.listarTodos();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastrar documento")
    public DocumentoResponseDTO criar(@Valid @RequestBody DocumentoRequestDTO dto) {
        return service.criar(dto);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Alterar documento (publica novo evento)")
    public DocumentoResponseDTO atualizar(@PathVariable Long id, @Valid @RequestBody DocumentoRequestDTO dto) {
        return service.atualizar(id, dto);
    }

    // Devolve o texto completo do documento (para o front ou para conferir o que o RAG indexou).
    @GetMapping(value = "/{id}/conteudo", produces = MediaType.TEXT_PLAIN_VALUE + ";charset=UTF-8")
    @Operation(summary = "Conteudo (texto) do documento")
    public String conteudo(@PathVariable Long id) {
        return service.buscarConteudo(id);
    }
}
