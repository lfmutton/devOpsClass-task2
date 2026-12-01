package com.exemplo.usuario.recomendacao.internal.service;

import com.exemplo.usuario.documento.DocumentoPublicadoEvent;
import com.exemplo.usuario.documento.DocumentoService;
import com.exemplo.usuario.documento.dto.DocumentoResponseDTO;
import java.util.List;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

// Indexa no pgvector os documentos institucionais do modulo documento.
// O texto vem pela API publica do modulo (DocumentoService.buscarConteudo), nunca pelo repository dele.
@Service
@Profile("postgres")
@ConditionalOnProperty(name = "plataforma.rag.habilitado", havingValue = "true", matchIfMissing = true)
public class IndexacaoDocumentosService {

    private final DocumentoService documentos;
    private final VectorStore vectorStore;

    public IndexacaoDocumentosService(DocumentoService documentos, VectorStore vectorStore) {
        this.documentos = documentos;
        this.vectorStore = vectorStore;
    }

    // Criou ou alterou: apaga os trechos antigos e grava os novos.
    // Sem apagar, um documento que encolheu deixaria trechos velhos no indice.
    public void indexar(DocumentoPublicadoEvent evento) {
        String conteudo = documentos.buscarConteudo(evento.documentoId());
        vectorStore.delete(TrechosDocumento.filtroDoDocumento(evento.documentoId()));
        vectorStore.add(TrechosDocumento.de(evento, conteudo));
    }

    // Reindexa todos os documentos (ex.: cadastrados com o RAG desligado ou o Gemini fora do ar).
    public int indexarTodos() {
        List<DocumentoResponseDTO> todos = documentos.listarTodos();
        for (DocumentoResponseDTO doc : todos) {
            indexar(new DocumentoPublicadoEvent(doc.id(), doc.titulo(), doc.cursoId()));
        }
        return todos.size();
    }
}
