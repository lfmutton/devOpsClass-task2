package com.exemplo.usuario.colaborador.internal.controller;

import com.exemplo.usuario.colaborador.ColaboradorJaCadastradoException;
import com.exemplo.usuario.colaborador.ColaboradorService;
import com.exemplo.usuario.colaborador.dto.ColaboradorRequestDTO;
import com.exemplo.usuario.colaborador.dto.ColaboradorResponseDTO;
import com.exemplo.usuario.shared.RecursoNaoEncontradoException;
import com.exemplo.usuario.shared.controller.ApiExceptionHandler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Testes HTTP do controller (MockMvc standalone, com o ApiExceptionHandler global junto):
// confere os status do RF01 e que os handlers do controller ganham do 400 global.
class ColaboradorRestControllerTest {

    private ColaboradorService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(ColaboradorService.class);
        mvc = MockMvcBuilders.standaloneSetup(new ColaboradorRestController(service))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void cadastrarDevolve201ComOColaborador() throws Exception {
        when(service.criar(any(ColaboradorRequestDTO.class)))
                .thenReturn(new ColaboradorResponseDTO(1L, "Ana", "ana@empresa.com", "Analista", "TI"));

        mvc.perform(post("/api/colaboradores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Ana", "email": "ana@empresa.com", "cargo": "Analista", "area": "TI", "senha": "segredo1"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("ana@empresa.com"));
    }

    @Test
    void cadastrarSemNomeEComEmailInvalidoDevolve400() throws Exception {
        mvc.perform(post("/api/colaboradores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": " ", "email": "nao-e-email", "senha": "123"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.nome").value("Nome e obrigatorio"))
                .andExpect(jsonPath("$.erros.email").value("E-mail invalido"))
                .andExpect(jsonPath("$.erros.senha").value("Senha deve ter de 6 a 72 caracteres"));

        verify(service, never()).criar(any());
    }

    @Test
    void cadastrarEmailRepetidoDevolve409() throws Exception {
        when(service.criar(any(ColaboradorRequestDTO.class)))
                .thenThrow(new ColaboradorJaCadastradoException("ana@empresa.com"));

        mvc.perform(post("/api/colaboradores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Ana", "email": "ana@empresa.com", "senha": "segredo1"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.erro").value("Ja existe colaborador com o e-mail ana@empresa.com"));
    }

    @Test
    void listarDevolveTodos() throws Exception {
        when(service.listarTodos()).thenReturn(List.of(
                new ColaboradorResponseDTO(1L, "Ana", "ana@empresa.com", null, null),
                new ColaboradorResponseDTO(2L, "Bia", "bia@empresa.com", null, null)));

        mvc.perform(get("/api/colaboradores"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].nome").value("Bia"));
    }

    @Test
    void consultarPorIdDevolveOColaborador() throws Exception {
        when(service.buscarPorId(1L))
                .thenReturn(new ColaboradorResponseDTO(1L, "Ana", "ana@empresa.com", "Analista", "TI"));

        mvc.perform(get("/api/colaboradores/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Ana"))
                .andExpect(jsonPath("$.cargo").value("Analista"));
    }

    @Test
    void consultarIdInexistenteDevolve404() throws Exception {
        when(service.buscarPorId(99L)).thenThrow(new RecursoNaoEncontradoException("Colaborador nao encontrado"));

        mvc.perform(get("/api/colaboradores/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erro").value("Colaborador nao encontrado"));
    }
}
