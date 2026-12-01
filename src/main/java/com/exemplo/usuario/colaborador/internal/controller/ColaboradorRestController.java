package com.exemplo.usuario.colaborador.internal.controller;

import com.exemplo.usuario.colaborador.ColaboradorJaCadastradoException;
import com.exemplo.usuario.colaborador.ColaboradorService;
import com.exemplo.usuario.colaborador.dto.ColaboradorRequestDTO;
import com.exemplo.usuario.colaborador.dto.ColaboradorResponseDTO;
import com.exemplo.usuario.shared.RecursoNaoEncontradoException;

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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

// Camada: CONTROLLER (interna do modulo colaborador).
// RF01: cadastro e consulta de colaboradores.
@RestController
@RequestMapping("/api/colaboradores")
@Tag(name = "Colaboradores")
public class ColaboradorRestController {

    private final ColaboradorService service;

    public ColaboradorRestController(ColaboradorService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Listar colaboradores")
    public List<ColaboradorResponseDTO> listar() {
        return service.listarTodos();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar colaborador por id")
    public ColaboradorResponseDTO buscar(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastrar colaborador")
    public ColaboradorResponseDTO criar(@Valid @RequestBody ColaboradorRequestDTO dto) {
        return service.criar(dto);
    }

    // O ApiExceptionHandler global devolve 400 para qualquer RuntimeException;
    // aqui os casos do modulo ganham o status certo.
    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<Map<String, Object>> naoEncontrado(RecursoNaoEncontradoException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("status", 404, "erro", ex.getMessage()));
    }

    @ExceptionHandler(ColaboradorJaCadastradoException.class)
    public ResponseEntity<Map<String, Object>> jaCadastrado(ColaboradorJaCadastradoException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("status", 409, "erro", ex.getMessage()));
    }
}
