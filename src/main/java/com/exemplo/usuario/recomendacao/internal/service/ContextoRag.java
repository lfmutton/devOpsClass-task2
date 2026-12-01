package com.exemplo.usuario.recomendacao.internal.service;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import org.springframework.ai.document.Document;

// O que a busca no pgvector devolveu para uma recomendacao:
// - cursos: os candidatos a recomendacao (so eles podem ser recomendados);
// - documentos: trechos de documentos institucionais (ementa, trilha...) DOS MESMOS cursos,
//   usados so para explicar o motivo.
record ContextoRag(List<Document> cursos, List<Document> documentos) {

    static ContextoRag soCursos(List<Document> cursos) {
        return new ContextoRag(cursos, List.of());
    }

    // Tudo o que o Gemini viu: vai para o trace, que o RAGAS avalia.
    List<Document> todos() {
        return Stream.concat(cursos.stream(), documentos.stream()).toList();
    }

    // O cursoId volta do banco como Integer: compara pelo valor numerico.
    List<Document> documentosDoCurso(Long cursoId) {
        return documentos.stream().filter(doc -> Objects.equals(cursoId(doc), cursoId)).toList();
    }

    static Long cursoId(Document doc) {
        Object valor = doc.getMetadata().get("cursoId");
        return valor instanceof Number numero ? numero.longValue() : null;
    }
}
