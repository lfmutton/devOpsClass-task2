package com.exemplo.usuario.recomendacao.internal.controller;

import java.util.Map;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Fica no lugar do RecomendacaoRestController quando o core sobe sem LLM_API_KEY.
@RestController
@RequestMapping("/api/recomendacoes")
@Profile("postgres")
@ConditionalOnProperty(name = "plataforma.rag.habilitado", havingValue = "false")
public class RagDesligadoController {

    @PostMapping({"", "/indexacao"})
    public ResponseEntity<Map<String, Object>> desligado() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("status", 503, "erro", "RAG desligado: LLM_API_KEY nao configurada no .env"));
    }
}
