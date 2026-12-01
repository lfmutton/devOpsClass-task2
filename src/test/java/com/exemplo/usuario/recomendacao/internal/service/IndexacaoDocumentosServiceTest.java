package com.exemplo.usuario.recomendacao.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.exemplo.usuario.documento.DocumentoPublicadoEvent;
import com.exemplo.usuario.documento.DocumentoService;
import com.exemplo.usuario.documento.TipoDocumento;
import com.exemplo.usuario.documento.dto.DocumentoResponseDTO;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;

@ExtendWith(MockitoExtension.class)
class IndexacaoDocumentosServiceTest {

    @Mock
    private DocumentoService documentos;

    @Mock
    private VectorStore vectorStore;

    private IndexacaoDocumentosService service;

    @BeforeEach
    void setUp() {
        service = new IndexacaoDocumentosService(documentos, vectorStore);
    }

    @Test
    @SuppressWarnings("unchecked")
    void indexarApagaOsTrechosAntigosEGravaOsNovos() {
        when(documentos.buscarConteudo(5L)).thenReturn("Nivel intermediario. Pre-requisito: SELECT basico.");

        service.indexar(new DocumentoPublicadoEvent(5L, "Ementa SQL", 1L));

        InOrder ordem = inOrder(vectorStore);
        ordem.verify(vectorStore).delete("documentoId == 5");
        ArgumentCaptor<List<Document>> gravados = ArgumentCaptor.forClass(List.class);
        ordem.verify(vectorStore).add(gravados.capture());
        assertThat(gravados.getValue()).hasSize(1);
        assertThat(gravados.getValue().get(0).getText()).contains("Pre-requisito");
    }

    @Test
    void indexarTodosPassaPorCadaDocumento() {
        when(documentos.listarTodos()).thenReturn(List.of(
                new DocumentoResponseDTO(5L, "Ementa SQL", TipoDocumento.EMENTA, 1L, Instant.now()),
                new DocumentoResponseDTO(6L, "Politica", TipoDocumento.POLITICA, null, Instant.now())));
        when(documentos.buscarConteudo(5L)).thenReturn("Conteudo da ementa");
        when(documentos.buscarConteudo(6L)).thenReturn("Conteudo da politica");

        assertThat(service.indexarTodos()).isEqualTo(2);
        verify(vectorStore).delete("documentoId == 5");
        verify(vectorStore).delete("documentoId == 6");
        verify(vectorStore, org.mockito.Mockito.times(2)).add(anyList());
    }
}
