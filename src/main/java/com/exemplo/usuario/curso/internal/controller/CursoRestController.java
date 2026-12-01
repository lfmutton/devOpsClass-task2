package com.exemplo.usuario.curso.internal.controller;

import com.exemplo.usuario.curso.CursoService;
import com.exemplo.usuario.curso.dto.CursoRequestDTO;
import com.exemplo.usuario.curso.dto.CursoResponseDTO;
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

// Camada: CONTROLLER (interna do modulo curso).
// Controller conversa com HTTP.
// Ela recebe requisicoes, chama a camada de service e devolve JSON.
// Fica no .internal porque nenhum outro modulo precisa chama-la: so o HTTP.
@RestController
@RequestMapping("/api/cursos")
@Tag(name = "Cursos")
public class CursoRestController {

    private final CursoService service;

    // Injecao de dependencia por construtor.
    // O Spring Container cria o CursoService e o entrega aqui.
    public CursoRestController(CursoService service) {
        this.service = service;
    }

    // Mapeia HTTP GET para listar recursos.
    @GetMapping
    @Operation(summary = "Listar cursos")
    public List<CursoResponseDTO> listar() {
        return service.listarTodos();
    }

    // RF01: consulta de um curso pelo id. Curso inexistente -> 404 (handler abaixo).
    @GetMapping("/{id}")
    @Operation(summary = "Consultar curso por id")
    public CursoResponseDTO buscar(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    // Mapeia HTTP POST para criacao de recurso (201 Created).
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Criar curso")
    public CursoResponseDTO criar(@Valid @RequestBody CursoRequestDTO dto) {
        // @RequestBody converte JSON em objeto Java.
        // @Valid executa as validacoes do DTO antes de chegar na regra de negocio.
        return service.criar(dto);
    }

    // O ApiExceptionHandler global devolve 400 para qualquer RuntimeException;
    // aqui "curso nao encontrado" ganha o 404 certo.
    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<Map<String, Object>> naoEncontrado(RecursoNaoEncontradoException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("status", 404, "erro", ex.getMessage()));
    }
}
