package com.exemplo.usuario.recomendacao.internal.controller;

import com.exemplo.usuario.recomendacao.internal.dto.RecomendacaoRequestDTO;
import com.exemplo.usuario.recomendacao.internal.dto.RecomendacaoResponseDTO;
import com.exemplo.usuario.recomendacao.internal.service.IndexacaoCursosService;
import com.exemplo.usuario.recomendacao.internal.service.IndexacaoDocumentosService;
import com.exemplo.usuario.recomendacao.internal.service.RagIndisponivelException;
import com.exemplo.usuario.recomendacao.internal.service.RecomendacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Camada: CONTROLLER (interna do modulo recomendacao).
// Expoe por HTTP as operacoes do RAG: indexar cursos e documentos e recomendar cursos.
@RestController
@RequestMapping("/api/recomendacoes")
@Tag(name = "Recomendacoes")
@Profile("postgres")
@ConditionalOnProperty(name = "plataforma.rag.habilitado", havingValue = "true", matchIfMissing = true)
public class RecomendacaoRestController {

    private final IndexacaoCursosService cursos;
    private final IndexacaoDocumentosService documentos;
    private final RecomendacaoService recomendacao;

    public RecomendacaoRestController(IndexacaoCursosService cursos, IndexacaoDocumentosService documentos,
                                      RecomendacaoService recomendacao) {
        this.cursos = cursos;
        this.documentos = documentos;
        this.recomendacao = recomendacao;
    }

    // Reindexa todos os cursos e documentos no pgvector (gera embeddings com o Gemini).
    @PostMapping("/indexacao")
    @Operation(summary = "Indexar cursos e documentos no RAG")
    public Map<String, Integer> indexar() {
        return Map.of("cursosIndexados", cursos.indexarTodos(),
                "documentosIndexados", documentos.indexarTodos());
    }

    // RF03: recomenda cursos a partir do nivel e das competencias do colaborador.
    @PostMapping
    @Operation(summary = "Recomendar cursos (RAG)")
    public RecomendacaoResponseDTO recomendar(@Valid @RequestBody RecomendacaoRequestDTO pedido) {
        return recomendacao.recomendar(pedido);
    }

    // Gemini ou pgvector fora do ar: 503 (temporario), e nao 400 (erro do cliente).
    // Um @ExceptionHandler no proprio controller tem prioridade sobre o ApiExceptionHandler global.
    @ExceptionHandler(RagIndisponivelException.class)
    public ResponseEntity<Map<String, Object>> ragIndisponivel(RagIndisponivelException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("status", 503, "erro", ex.getMessage()));
    }
}