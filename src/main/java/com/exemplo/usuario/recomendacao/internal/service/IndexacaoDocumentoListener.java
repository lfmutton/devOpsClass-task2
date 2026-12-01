package com.exemplo.usuario.recomendacao.internal.service;

import com.exemplo.usuario.documento.DocumentoPublicadoEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

// Reage a um documento criado ou alterado indexando-o no RAG (mesma ideia do IndexacaoCursoListener).
// Roda depois do commit: so indexa o que foi salvo, e o Gemini fora do ar nao desfaz o cadastro.
// Se falhar, basta chamar POST /api/recomendacoes/indexacao depois.
@Component
@Profile("postgres")
@ConditionalOnProperty(name = "plataforma.rag.habilitado", havingValue = "true", matchIfMissing = true)
public class IndexacaoDocumentoListener {

    private static final Logger log = LoggerFactory.getLogger(IndexacaoDocumentoListener.class);

    private final IndexacaoDocumentosService indexacao;

    public IndexacaoDocumentoListener(IndexacaoDocumentosService indexacao) {
        this.indexacao = indexacao;
    }

    @TransactionalEventListener
    public void aoPublicarDocumento(DocumentoPublicadoEvent evento) {
        try {
            indexacao.indexar(evento);
        } catch (RuntimeException e) {
            log.warn("Documento {} nao foi indexado no RAG; use POST /api/recomendacoes/indexacao: {}",
                    evento.documentoId(), e.getMessage());
        }
    }
}
