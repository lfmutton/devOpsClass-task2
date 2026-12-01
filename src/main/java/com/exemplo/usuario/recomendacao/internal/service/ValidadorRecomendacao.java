package com.exemplo.usuario.recomendacao.internal.service;

import com.exemplo.usuario.recomendacao.internal.dto.CursoRecomendadoDTO;
import com.exemplo.usuario.recomendacao.internal.dto.FonteDTO;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.springframework.ai.document.Document;

// Filtra as sugestoes do Gemini: so passam cursos que vieram da busca no pgvector.
// Assim um ID inventado (alucinacao) nunca chega ao usuario.
// As fontes de cada curso: o proprio curso + os trechos de documentos dele que o Gemini viu.
final class ValidadorRecomendacao {

    static final int MAXIMO = 3;

    private ValidadorRecomendacao() {
    }

    static List<CursoRecomendadoDTO> validar(List<RespostaGemini.Sugestao> sugestoes, ContextoRag contexto) {
        Map<Long, Document> porCurso = new HashMap<>();
        for (Document doc : contexto.cursos()) {
            porCurso.putIfAbsent(ContextoRag.cursoId(doc), doc);
        }
        Map<Long, CursoRecomendadoDTO> aceitos = new LinkedHashMap<>();
        for (RespostaGemini.Sugestao sugestao : sugestoes) {
            Document curso = porCurso.get(sugestao.cursoId());
            if (curso != null) {
                aceitos.putIfAbsent(sugestao.cursoId(),
                        paraDTO(sugestao, curso, contexto.documentosDoCurso(sugestao.cursoId())));
            }
        }
        return aceitos.values().stream().limit(MAXIMO).toList();
    }

    private static CursoRecomendadoDTO paraDTO(RespostaGemini.Sugestao sugestao, Document curso,
                                               List<Document> documentos) {
        String titulo = (String) curso.getMetadata().get("titulo");
        // method reference (e nao lambda): o JaCoCo nao conta como metodo extra na complexidade
        List<FonteDTO> fontes = Stream.concat(Stream.of(curso), documentos.stream())
                .map(ValidadorRecomendacao::fonte).toList();
        return new CursoRecomendadoDTO(sugestao.cursoId(), titulo, sugestao.motivo(), fontes);
    }

    private static FonteDTO fonte(Document doc) {
        return new FonteDTO((String) doc.getMetadata().get("titulo"), doc.getText());
    }
}
