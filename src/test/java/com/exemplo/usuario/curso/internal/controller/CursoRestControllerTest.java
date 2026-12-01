package com.exemplo.usuario.curso.internal.controller;

import com.exemplo.usuario.curso.CursoService;
import com.exemplo.usuario.curso.dto.CursoResponseDTO;
import com.exemplo.usuario.shared.RecursoNaoEncontradoException;
import com.exemplo.usuario.shared.controller.ApiExceptionHandler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Testes HTTP do controller de cursos (RF01: cadastro e consulta).
class CursoRestControllerTest {

    private CursoService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(CursoService.class);
        mvc = MockMvcBuilders.standaloneSetup(new CursoRestController(service))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void listarDevolveOsCursos() throws Exception {
        when(service.listarTodos()).thenReturn(List.of(new CursoResponseDTO(1L, "Java", "Curso de Java")));

        mvc.perform(get("/api/cursos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].titulo").value("Java"));
    }

    @Test
    void consultarPorIdDevolveOCurso() throws Exception {
        when(service.buscarPorId(1L)).thenReturn(new CursoResponseDTO(1L, "Java", "Curso de Java"));

        mvc.perform(get("/api/cursos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.titulo").value("Java"));
    }

    @Test
    void consultarIdInexistenteDevolve404() throws Exception {
        when(service.buscarPorId(99L)).thenThrow(new RecursoNaoEncontradoException("Curso nao encontrado"));

        mvc.perform(get("/api/cursos/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erro").value("Curso nao encontrado"));
    }

    @Test
    void cadastrarSemTituloContinuaDevolvendo400() throws Exception {
        mvc.perform(post("/api/cursos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo": ""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.titulo").value("Titulo e obrigatorio"));
    }
}
