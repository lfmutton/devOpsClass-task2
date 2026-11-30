package com.exemplo.usuario.recomendacao.internal.service;

import com.exemplo.usuario.recomendacao.internal.dto.CursoRecomendadoDTO;
import com.exemplo.usuario.recomendacao.internal.dto.FonteDTO;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.ai.document.Document;

// Filtra as sugestoes do Gemini: so passam cursos que vieram da busca no pgvector.
// Assim um ID inventado (alucinacao) nunca chega ao usuario.
final class ValidadorRecomendacao {

    static final int MAXIMO = 3;

    private ValidadorRecomendacao() {
    }

    static List<CursoRecomendadoDTO> validar(List<RespostaGemini.Sugestao> sugestoes, List<Document> recuperados) {
        Map<Long, Document> porCurso = new HashMap<>();
        for (Document doc : recuperados) {
            porCurso.putIfAbsent(((Number) doc.getMetadata().get("cursoId")).longValue(), doc);
        }
        Map<Long, CursoRecomendadoDTO> aceitos = new LinkedHashMap<>();
        for (RespostaGemini.Sugestao sugestao : sugestoes) {
            Document fonte = porCurso.get(sugestao.cursoId());
            if (fonte != null) {
                aceitos.putIfAbsent(sugestao.cursoId(), paraDTO(sugestao, fonte));
            }
        }
        return aceitos.values().stream().limit(MAXIMO).toList();
    }

    private static CursoRecomendadoDTO paraDTO(RespostaGemini.Sugestao sugestao, Document fonte) {
        String titulo = (String) fonte.getMetadata().get("titulo");
        return new CursoRecomendadoDTO(sugestao.cursoId(), titulo, sugestao.motivo(),
                List.of(new FonteDTO(titulo, fonte.getText())));
    }
}