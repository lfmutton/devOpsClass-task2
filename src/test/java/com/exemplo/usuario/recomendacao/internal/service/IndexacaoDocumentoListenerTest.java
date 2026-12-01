package com.exemplo.usuario.recomendacao.internal.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import com.exemplo.usuario.documento.DocumentoPublicadoEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class IndexacaoDocumentoListenerTest {

    @Mock
    private IndexacaoDocumentosService indexacao;

    @InjectMocks
    private IndexacaoDocumentoListener listener;

    private final DocumentoPublicadoEvent evento = new DocumentoPublicadoEvent(5L, "Ementa SQL", 1L);

    @Test
    void deveIndexarODocumentoPublicado() {
        listener.aoPublicarDocumento(evento);

        verify(indexacao).indexar(evento);
    }

    @Test
    void falhaNoGeminiNaoDerrubaOCadastro() {
        doThrow(new RuntimeException("Gemini fora do ar")).when(indexacao).indexar(evento);

        assertThatCode(() -> listener.aoPublicarDocumento(evento)).doesNotThrowAnyException();
    }
}
