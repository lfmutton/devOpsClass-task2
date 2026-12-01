package com.exemplo.usuario.recomendacao.internal.service;

import java.util.List;
import java.util.stream.Collectors;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

// R do RAG: busca por similaridade no pgvector (o Gemini gera o embedding da consulta).
// Duas buscas:
// 1. os cursos mais parecidos com o pedido (os candidatos);
// 2. os trechos de documentos (ementa, trilha...) SO desses cursos, para explicar o motivo.
//    Sem cursos nao ha o que explicar: a 2a busca nem acontece (economiza uma chamada ao Gemini).
final class BuscaRag {

    static final int TOP_K = 5;
    static final int TOP_K_DOCUMENTOS = 3;
    static final String FILTRO_CURSOS = "origem == 'CURSO'";

    private final VectorStore vectorStore;

    BuscaRag(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    ContextoRag buscar(String consulta) {
        try {
            List<Document> cursos = buscar(consulta, TOP_K, FILTRO_CURSOS);
            if (cursos.isEmpty()) {
                return ContextoRag.soCursos(cursos);
            }
            return new ContextoRag(cursos, buscar(consulta, TOP_K_DOCUMENTOS, filtroDocumentos(cursos)));
        } catch (RuntimeException e) {
            throw new RagIndisponivelException("Busca semantica indisponivel", e);
        }
    }

    // ex.: origem == 'DOCUMENTO' && cursoId in [1,4]
    static String filtroDocumentos(List<Document> cursos) {
        String ids = cursos.stream().map(ContextoRag::cursoId).map(String::valueOf)
                .collect(Collectors.joining(","));
        return "origem == 'DOCUMENTO' && cursoId in [" + ids + "]";
    }

    private List<Document> buscar(String consulta, int topK, String filtro) {
        return vectorStore.similaritySearch(SearchRequest.builder()
                .query(consulta)
                .topK(topK)
                .filterExpression(filtro)
                .build());
    }
}
