package com.exemplo.usuario.matricula.internal.controller;

import com.exemplo.usuario.matricula.internal.dto.MinhaMatriculaRequestDTO;
import com.exemplo.usuario.matricula.internal.service.MinhasMatriculasService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import com.exemplo.usuario.matricula.internal.dto.ConcluirMatriculaRequestDTO;
import com.exemplo.usuario.matricula.internal.dto.MatriculaRequestDTO;
import com.exemplo.usuario.matricula.internal.dto.MatriculaResponseDTO;
import com.exemplo.usuario.matricula.internal.service.MatriculaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Camada: CONTROLLER.
// Responsavel por expor os endpoints de matricula.
@RestController
@RequestMapping("/api/matriculas")
@Tag(name = "Matriculas")
public class MatriculaRestController {

    private final MatriculaService service;
    private final MinhasMatriculasService minhas;

    // Injecao de dependencia por construtor.
    public MatriculaRestController(MatriculaService service, MinhasMatriculasService minhas) {
        this.service = service;
        this.minhas = minhas;
    }

    // Matricula de quem esta logado: o usuario vem do JWT, sem digitar o id.
    @PostMapping("/minhas")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Matricular o colaborador logado em um curso")
    public MatriculaResponseDTO matricularMe(@AuthenticationPrincipal Jwt sessao,
                                             @Valid @RequestBody MinhaMatriculaRequestDTO dto) {
        return minhas.matricular(sessao, dto.cursoId(), dto.bonus());
    }

    @GetMapping("/minhas")
    @Operation(summary = "Listar as matriculas do colaborador logado")
    public List<MatriculaResponseDTO> listarMinhas(@AuthenticationPrincipal Jwt sessao) {
        return minhas.listar(sessao);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Matricular usuario em um curso")
    public MatriculaResponseDTO matricular(@Valid @RequestBody MatriculaRequestDTO dto) {
        // Controller extrai os dados do DTO e repassa para a camada de servico.
        return service.matricular(dto.getUsuarioId(), dto.getCursoId(), dto.isBonus());
    }

    // @PutMapping costuma ser usado para atualizacao.
    @PutMapping("/{id}/concluir")
    @Operation(summary = "Concluir matricula com nota final")
    public MatriculaResponseDTO concluir(@PathVariable Long id,
                                         @Valid @RequestBody ConcluirMatriculaRequestDTO dto) {
        // @PathVariable pega o id diretamente da URL.
        return service.concluir(id, dto.getNotaFinal());
    }

    @GetMapping("/usuario/{usuarioId}")
    @Operation(summary = "Listar matriculas por usuario")
    public List<MatriculaResponseDTO> listarPorUsuario(@PathVariable Long usuarioId) {
        return service.listarPorUsuario(usuarioId);
    }
}
