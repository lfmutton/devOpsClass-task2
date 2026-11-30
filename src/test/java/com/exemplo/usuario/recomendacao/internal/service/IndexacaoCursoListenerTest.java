package com.exemplo.usuario.recomendacao.internal.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import com.exemplo.usuario.curso.CursoCriadoEvent;
import com.exemplo.usuario.curso.dto.CursoResponseDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class IndexacaoCursoListenerTest {

    @Mock
    private IndexacaoCursosService indexacao;

    @InjectMocks
    private IndexacaoCursoListener listener;

    private final CursoResponseDTO curso = new CursoResponseDTO(9L, "Docker", "Containers");

    @Test
    void deveIndexarOCursoCriado() {
        listener.aoCriarCurso(new CursoCriadoEvent(curso));

        verify(indexacao).indexar(curso);
    }

    @Test
    void falhaNoGeminiNaoDerrubaOCadastro() {
        doThrow(new RuntimeException("Gemini fora do ar")).when(indexacao).indexar(curso);

        assertThatCode(() -> listener.aoCriarCurso(new CursoCriadoEvent(curso)))
                .doesNotThrowAnyException();
    }
}