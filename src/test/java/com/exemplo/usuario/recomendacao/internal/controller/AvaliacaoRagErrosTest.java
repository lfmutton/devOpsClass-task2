package com.exemplo.usuario.recomendacao.internal.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.exemplo.usuario.recomendacao.internal.service.AvaliacaoRagService;
import com.exemplo.usuario.recomendacao.internal.service.RagIndisponivelException;
import com.exemplo.usuario.shared.RecursoNaoEncontradoException;
import com.exemplo.usuario.shared.controller.ApiExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.RestControllerAdvice;

class AvaliacaoRagErrosTest {

    private final AvaliacaoRagErros erros = new AvaliacaoRagErros();

    @Test
    void naoEncontradoVira404() {
        var resposta = erros.naoEncontrado(new RecursoNaoEncontradoException("Trace nao encontrado"));

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(resposta.getBody()).containsEntry("erro", "Trace nao encontrado");
    }

    @Test
    void servicoForaDoArVira503() {
        var resposta = erros.indisponivel(
                new RagIndisponivelException("Servico de avaliacao indisponivel", new RuntimeException()));

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    void ganhaDoHandlerGlobalQueDevolveria400() throws Exception {
        // o global (ApiExceptionHandler) pega qualquer RuntimeException; vem primeiro na lista de proposito
        AvaliacaoRagService servico = mock(AvaliacaoRagService.class);
        when(servico.resultado("x")).thenThrow(new RecursoNaoEncontradoException("Avaliacao nao encontrada"));
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new AvaliacaoRagRestController(servico))
                .setControllerAdvice(new ApiExceptionHandler(), new AvaliacaoRagErros())
                .build();

        mvc.perform(get("/api/recomendacoes/avaliacoes/x"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erro").value("Avaliacao nao encontrada"));
    }

    @Test
    void soValeParaOControllerDaAvaliacao() {
        // sem isso, o 404 daqui mudaria o 400 que os outros modulos devolvem
        var advice = AvaliacaoRagErros.class.getAnnotation(RestControllerAdvice.class);

        assertThat(advice.assignableTypes()).containsExactly(AvaliacaoRagRestController.class);
    }
}
