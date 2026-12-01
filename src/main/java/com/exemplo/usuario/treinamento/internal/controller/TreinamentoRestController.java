package com.exemplo.usuario.treinamento.internal.controller;

import java.net.URI;
import java.util.Map;

import com.exemplo.usuario.shared.RecursoNaoEncontradoException;
import com.exemplo.usuario.treinamento.internal.dto.SolicitacaoTreinamentoResponseDTO;
import com.exemplo.usuario.treinamento.internal.dto.SolicitarTreinamentoDTO;
import com.exemplo.usuario.treinamento.internal.service.SolicitacaoTreinamentoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/treinamentos")
@Tag(name = "Treinamentos")
public class TreinamentoRestController {

    private final SolicitacaoTreinamentoService service;

    public TreinamentoRestController(SolicitacaoTreinamentoService service) {
        this.service = service;
    }

    // 202: o pedido foi aceito, o treino roda depois no ml. O status sai no GET do Location.
    @PostMapping
    @Operation(summary = "Solicitar treinamento de uma nova versao do modelo")
    public ResponseEntity<SolicitacaoTreinamentoResponseDTO> solicitar(@Valid @RequestBody SolicitarTreinamentoDTO dto) {
        SolicitacaoTreinamentoResponseDTO criada = service.solicitar(dto.datasetRef());
        return ResponseEntity.accepted()
                .location(URI.create("/api/treinamentos/" + criada.id()))
                .body(criada);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar status de uma solicitacao de treinamento")
    public SolicitacaoTreinamentoResponseDTO buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    // o handler global devolve 400 pra qualquer RuntimeException; aqui o certo e 404
    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<Map<String, Object>> naoEncontrado(RecursoNaoEncontradoException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("status", 404, "erro", ex.getMessage()));
    }
}
