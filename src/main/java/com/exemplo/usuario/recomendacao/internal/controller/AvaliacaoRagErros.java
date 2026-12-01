package com.exemplo.usuario.recomendacao.internal.controller;

import com.exemplo.usuario.recomendacao.internal.service.RagIndisponivelException;
import com.exemplo.usuario.shared.RecursoNaoEncontradoException;
import java.util.Map;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Erros da avaliacao do RAG. Fica separado do controller para manter cada classe
// com complexidade <= 7 (JaCoCo). So vale para o AvaliacaoRagRestController.
// HIGHEST_PRECEDENCE: precisa ganhar do handler global do shared (que devolve 400).
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = AvaliacaoRagRestController.class)
public class AvaliacaoRagErros {

    // Trace ou avaliacao inexistente: 404 (o handler global devolveria 400).
    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<Map<String, Object>> naoEncontrado(RecursoNaoEncontradoException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("status", 404, "erro", ex.getMessage()));
    }

    // Servico de avaliacao fora do ar: 503, igual ao RAG.
    @ExceptionHandler(RagIndisponivelException.class)
    public ResponseEntity<Map<String, Object>> indisponivel(RagIndisponivelException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("status", 503, "erro", ex.getMessage()));
    }
}
