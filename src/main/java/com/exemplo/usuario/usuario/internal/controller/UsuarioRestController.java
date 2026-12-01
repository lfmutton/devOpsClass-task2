package com.exemplo.usuario.usuario.internal.controller;

import com.exemplo.usuario.usuario.dto.UsuarioResponseDTO;
import com.exemplo.usuario.usuario.internal.service.ConsultaUsuarioService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Camada: CONTROLLER.
// Esta camada fala com o mundo externo via HTTP.
// So leitura: o usuario (perfil de aluno) nasce quando o colaborador cria a conta na home.
@RestController
@RequestMapping("/api/usuarios")
@Tag(name = "Usuarios")
public class UsuarioRestController {

    private final ConsultaUsuarioService consultaService;

    // DI por construtor: o Spring injeta os beans anotados com @Service.
    public UsuarioRestController(ConsultaUsuarioService consultaService) {
        this.consultaService = consultaService;
    }

    @GetMapping
    @Operation(summary = "Listar usuarios")
    public List<UsuarioResponseDTO> listar() {
        return consultaService.listarTodos();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar usuario por id")
    public UsuarioResponseDTO buscar(@PathVariable Long id) {
        return consultaService.buscarPorId(id);
    }
}
