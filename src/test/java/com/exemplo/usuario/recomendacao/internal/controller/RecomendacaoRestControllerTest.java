package com.exemplo.usuario.recomendacao.internal.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.exemplo.usuario.recomendacao.internal.dto.CursoRecomendadoDTO;
import com.exemplo.usuario.recomendacao.internal.dto.FonteDTO;
import com.exemplo.usuario.recomendacao.internal.dto.RecomendacaoRequestDTO;
import com.exemplo.usuario.recomendacao.internal.dto.RecomendacaoResponseDTO;
import com.exemplo.usuario.recomendacao.internal.service.IndexacaoCursosService;
import com.exemplo.usuario.recomendacao.internal.service.IndexacaoDocumentosService;
import com.exemplo.usuario.recomendacao.internal.service.RagIndisponivelException;
import com.exemplo.usuario.recomendacao.internal.service.RecomendacaoService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class RecomendacaoRestControllerTest {

    @Mock
    private IndexacaoCursosService cursos;

    @Mock
    private IndexacaoDocumentosService documentos;

    @Mock
    private RecomendacaoService recomendacao;

    private RecomendacaoRestController controller;

    @BeforeEach
    void setUp() {
        controller = new RecomendacaoRestController(cursos, documentos, recomendacao);
    }

    @Test
    void deveDevolverQuantosCursosEDocumentosForamIndexados() {
        when(cursos.indexarTodos()).thenReturn(3);
        when(documentos.indexarTodos()).thenReturn(2);

        assertThat(controller.indexar())
                .containsEntry("cursosIndexados", 3)
                .containsEntry("documentosIndexados", 2);
    }

    @Test
    void deveDevolverAsRecomendacoesDoServico() {
        var pedido = new RecomendacaoRequestDTO(42L, "INICIANTE", List.of("sql"));
        var esperado = new RecomendacaoResponseDTO(List.of(new CursoRecomendadoDTO(
                1L, "SQL Avancado", "Base para SQL", List.of(new FonteDTO("SQL Avancado", "Curso: SQL")))));
        when(recomendacao.recomendar(pedido)).thenReturn(esperado);

        assertThat(controller.recomendar(pedido)).isEqualTo(esperado);
    }

    @Test
    void ragIndisponivelViraServiceUnavailable() {
        var resposta = controller.ragIndisponivel(
                new RagIndisponivelException("Gemini indisponivel", new RuntimeException()));

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(resposta.getBody()).containsEntry("erro", "Gemini indisponivel");
    }
}