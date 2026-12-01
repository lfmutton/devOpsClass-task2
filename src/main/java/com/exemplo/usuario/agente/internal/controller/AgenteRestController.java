package com.exemplo.usuario.agente.internal.controller;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.exemplo.usuario.agente.internal.dto.ConsentimentoRequestDTO;
import com.exemplo.usuario.agente.internal.dto.ConsentimentoResponseDTO;
import com.exemplo.usuario.agente.internal.dto.RegistroAuditoriaDTO;
import com.exemplo.usuario.agente.internal.dto.TarefaAgenteRequestDTO;
import com.exemplo.usuario.agente.internal.dto.TarefaAgenteResponseDTO;
import com.exemplo.usuario.agente.internal.service.ConsentimentoService;
import com.exemplo.usuario.agente.internal.service.TarefaAgenteService;
import com.exemplo.usuario.shared.RecursoNaoEncontradoException;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Lado das pessoas (HTTP Basic, /api/**): consentimento, criar tarefa e ver a auditoria.
@RestController
@Tag(name = "Agentes")
public class AgenteRestController {

    private final ConsentimentoService consentimentos;
    private final TarefaAgenteService tarefas;

    public AgenteRestController(ConsentimentoService consentimentos, TarefaAgenteService tarefas) {
        this.consentimentos = consentimentos;
        this.tarefas = tarefas;
    }

    @PostMapping("/api/consentimentos")
    @Operation(summary = "Colaborador autoriza o agente a usar ferramentas")
    public ResponseEntity<ConsentimentoResponseDTO> conceder(@Valid @RequestBody ConsentimentoRequestDTO dto) {
        ConsentimentoResponseDTO criado = consentimentos.conceder(dto);
        return ResponseEntity.created(URI.create("/api/consentimentos/" + criado.id())).body(criado);
    }

    @DeleteMapping("/api/consentimentos/{id}")
    @Operation(summary = "Revogar consentimento (vale na hora pras ferramentas)")
    public ConsentimentoResponseDTO revogar(@PathVariable UUID id) {
        return consentimentos.revogar(id);
    }

    @GetMapping("/api/consentimentos")
    @Operation(summary = "Listar consentimentos de um colaborador")
    public List<ConsentimentoResponseDTO> listar(@RequestParam Long colaboradorId) {
        return consentimentos.listar(colaboradorId);
    }

    @PostMapping("/api/agentes/tarefas")
    @Operation(summary = "Criar tarefa de agente (publica tarefa.agente)")
    public ResponseEntity<TarefaAgenteResponseDTO> criarTarefa(@Valid @RequestBody TarefaAgenteRequestDTO dto) {
        TarefaAgenteResponseDTO criada = tarefas.criar(dto);
        return ResponseEntity.accepted().body(criada);
    }

    @GetMapping("/api/agentes/auditoria")
    @Operation(summary = "Ultimas 100 chamadas de ferramentas (permitidas e negadas)")
    public List<RegistroAuditoriaDTO> auditoria(@RequestParam(required = false) Long colaboradorId) {
        return tarefas.auditoria(colaboradorId);
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<Map<String, Object>> naoEncontrado(RecursoNaoEncontradoException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("status", 404, "erro", ex.getMessage()));
    }
}
