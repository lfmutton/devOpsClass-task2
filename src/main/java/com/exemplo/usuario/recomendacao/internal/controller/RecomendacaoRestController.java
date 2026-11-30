package com.exemplo.usuario.recomendacao.internal.controller;

import com.exemplo.usuario.recomendacao.internal.service.IndexacaoCursosService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/api/recomendacoes")
@Tag(name = "Recomendacoes")
@Profile("postgres")
public class RecomendacaoRestController {

    private final IndexacaoCursosService indexacao;

    public RecomendacaoRestController(IndexacaoCursosService indexacao) {
        this.indexacao = indexacao;
    }

    // Reindexa todos os cursos no pgvector (gera embeddings com o Gemini).
    @PostMapping("/indexacao")
    @Operation(summary = "Indexar cursos no RAG")
    public Map<String, Integer> indexarCursos() {
        return Map.of("cursosIndexados", indexacao.indexarTodos());
    }
}