package com.exemplo.usuario.agente.internal.controller;

import java.util.Map;

import com.exemplo.usuario.agente.internal.domain.EscopoFerramenta;
import com.exemplo.usuario.agente.internal.dto.LembreteRequestDTO;
import com.exemplo.usuario.agente.internal.dto.LembreteResponseDTO;
import com.exemplo.usuario.agente.internal.seguranca.AcessoAgenteNegadoException;
import com.exemplo.usuario.agente.internal.seguranca.AutorizacaoFerramentas;
import com.exemplo.usuario.agente.internal.service.LembreteService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// Ferramentas que os agentes chamam (contracts/core-ferramentas.yaml).
// Por enquanto so lembretes; perfil e recomendacoes dependem do modulo avaliacao (pessoa 1).
@RestController
@RequestMapping("/ferramentas/colaboradores/{colaboradorId}")
@Tag(name = "Ferramentas dos agentes")
public class FerramentasRestController {

    private final AutorizacaoFerramentas autorizacao;
    private final LembreteService lembretes;

    public FerramentasRestController(AutorizacaoFerramentas autorizacao, LembreteService lembretes) {
        this.autorizacao = autorizacao;
        this.lembretes = lembretes;
    }

    @PostMapping("/lembretes")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Criar lembrete de acompanhamento (escopo ferramentas:lembretes:escrever)")
    public LembreteResponseDTO criarLembrete(@PathVariable Long colaboradorId,
                                             @Valid @RequestBody LembreteRequestDTO dto,
                                             @AuthenticationPrincipal Jwt token) {
        autorizacao.exigir(token, colaboradorId, EscopoFerramenta.LEMBRETES_ESCREVER, "criar_lembrete");
        return lembretes.criar(colaboradorId, dto, token.getSubject());
    }

    @ExceptionHandler(AcessoAgenteNegadoException.class)
    public ResponseEntity<Map<String, Object>> negado(AcessoAgenteNegadoException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("status", 403, "erro", ex.getMessage()));
    }
}
