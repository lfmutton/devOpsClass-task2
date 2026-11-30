package com.exemplo.usuario.recomendacao.internal.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.exemplo.usuario.recomendacao.internal.service.IndexacaoCursosService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RecomendacaoRestControllerTest {

    @Mock
    private IndexacaoCursosService indexacao;

    @Test
    void deveDevolverQuantosCursosForamIndexados() {
        when(indexacao.indexarTodos()).thenReturn(3);

        var resposta = new RecomendacaoRestController(indexacao).indexarCursos();

        assertThat(resposta).containsEntry("cursosIndexados", 3);
    }
}