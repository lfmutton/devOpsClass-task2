package com.exemplo.usuario.colaborador.internal.controller;

import com.exemplo.usuario.colaborador.internal.autenticacao.AutenticacaoService;
import com.exemplo.usuario.colaborador.internal.autenticacao.CredenciaisInvalidasException;
import com.exemplo.usuario.colaborador.internal.autenticacao.LoginRequestDTO;
import com.exemplo.usuario.colaborador.internal.autenticacao.SessaoDTO;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

// Camada: CONTROLLER (interna do modulo colaborador).
// Login da home: e-mail + senha -> JWT. Rota liberada no SecurityConfig.
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticacao")
public class AutenticacaoRestController {

    private final AutenticacaoService service;

    public AutenticacaoRestController(AutenticacaoService service) {
        this.service = service;
    }

    @PostMapping("/login")
    @Operation(summary = "Entrar com e-mail e senha e receber o JWT")
    public SessaoDTO entrar(@Valid @RequestBody LoginRequestDTO login) {
        return service.entrar(login);
    }

    @ExceptionHandler(CredenciaisInvalidasException.class)
    public ResponseEntity<Map<String, Object>> credenciaisInvalidas(CredenciaisInvalidasException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("status", 401, "erro", ex.getMessage()));
    }
}
