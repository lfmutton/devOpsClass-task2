package com.exemplo.usuario.recomendacao.internal.service;

import com.exemplo.usuario.curso.CursoService;
import com.exemplo.usuario.curso.dto.CursoResponseDTO;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("postgres")
@ConditionalOnProperty(name = "plataforma.rag.habilitado", havingValue = "true", matchIfMissing = true)
public class IndexacaoCursosService {
    private final CursoService cursos;
    private final VectorStore vectorStore;


    public IndexacaoCursosService(CursoService cursos, VectorStore vectorStore) {
        this.cursos = cursos;
        this.vectorStore = vectorStore;
    }

    public int indexarTodos() {
        List<Document> documentos = cursos.listarTodos().stream().map(IndexacaoCursosService::paraDocumento).toList();
        if(!documentos.isEmpty()) {
            vectorStore.add(documentos);
        }
        return documentos.size();
    }

    public void indexar(CursoResponseDTO curso) {
        vectorStore.add(List.of(paraDocumento(curso)));
    }

    static Document paraDocumento(CursoResponseDTO curso) {
        String texto = "Curso: " + curso.titulo() + ". Conteudo: "
                + Objects.requireNonNullElse(curso.descricao(), "");
        String id = UUID.nameUUIDFromBytes(("curso-" + curso.id()).getBytes(StandardCharsets.UTF_8))
                .toString();
        Map<String, Object> metadados = Map.of(
                "cursoId", curso.id(),
                "titulo", curso.titulo(),
                "origem", "CURSO");
        return new Document(id, texto, metadados);
    }
}
