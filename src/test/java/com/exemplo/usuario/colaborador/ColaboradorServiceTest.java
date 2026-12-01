package com.exemplo.usuario.colaborador;

import com.exemplo.usuario.colaborador.dto.ColaboradorRequestDTO;
import com.exemplo.usuario.colaborador.internal.domain.Colaborador;
import com.exemplo.usuario.colaborador.internal.domain.CredencialColaborador;
import com.exemplo.usuario.colaborador.internal.repository.ColaboradorRepository;
import com.exemplo.usuario.colaborador.internal.repository.CredencialColaboradorRepository;
import com.exemplo.usuario.shared.RecursoNaoEncontradoException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ColaboradorServiceTest {

    @Mock
    private ColaboradorRepository repository;

    @Mock
    private CredencialColaboradorRepository credenciais;

    @Mock
    private PasswordEncoder senhas;

    @Mock
    private ApplicationEventPublisher eventos;

    private ColaboradorService service;

    @BeforeEach
    void setUp() {
        service = new ColaboradorService(repository, credenciais, senhas, eventos);
    }

    @Test
    void deveListarColaboradoresConvertidosEmDTO() {
        when(repository.findAll()).thenReturn(List.of(
                new Colaborador("Ana", "ana@empresa.com", "Analista", "TI"),
                new Colaborador("Bia", "bia@empresa.com", null, null)));

        var resultado = service.listarTodos();

        assertEquals(2, resultado.size());
        assertEquals("Ana", resultado.get(0).nome());
        assertEquals("TI", resultado.get(0).area());
        assertEquals("bia@empresa.com", resultado.get(1).email());
    }

    @Test
    void deveRetornarListaVaziaQuandoNaoHaColaboradores() {
        when(repository.findAll()).thenReturn(List.of());
        assertTrue(service.listarTodos().isEmpty());
    }

    @Test
    void deveBuscarColaboradorPorId() {
        when(repository.findById(1L)).thenReturn(Optional.of(
                new Colaborador("Ana", "ana@empresa.com", "Analista", "TI")));

        var resultado = service.buscarPorId(1L);

        assertEquals("Ana", resultado.nome());
        assertEquals("Analista", resultado.cargo());
    }

    @Test
    void deveLancarExcecaoQuandoColaboradorNaoExiste() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        var erro = assertThrows(RecursoNaoEncontradoException.class, () -> service.buscarPorId(99L));

        assertEquals("Colaborador nao encontrado", erro.getMessage());
    }

    @Test
    void deveCriarColaboradorComDadosNormalizados() {
        when(repository.existsByEmailValor("ana@empresa.com")).thenReturn(false);
        when(repository.save(any(Colaborador.class))).thenAnswer(inv -> inv.getArgument(0));

        var resultado = service.criar(new ColaboradorRequestDTO(" Ana ", " Ana@Empresa.com ", " Analista ", "TI", "segredo1"));

        var captor = ArgumentCaptor.forClass(Colaborador.class);
        verify(repository).save(captor.capture());
        assertEquals("ana@empresa.com", captor.getValue().getEmail());
        assertEquals("Ana", resultado.nome());
        assertEquals("ana@empresa.com", resultado.email());
        assertEquals("Analista", resultado.cargo());
        // cadastro unico: o modulo usuario cria o perfil de aluno a partir deste evento
        verify(eventos).publishEvent(new ColaboradorCriadoEvent(null, "Ana", "ana@empresa.com"));
    }

    @Test
    void naoDeveCriarColaboradorComEmailRepetido() {
        // o e-mail e comparado ja normalizado (minusculo, sem espacos)
        when(repository.existsByEmailValor("ana@empresa.com")).thenReturn(true);

        var erro = assertThrows(ColaboradorJaCadastradoException.class,
                () -> service.criar(new ColaboradorRequestDTO("Ana", "ANA@empresa.com", null, null, "segredo1")));

        assertEquals("Ja existe colaborador com o e-mail ana@empresa.com", erro.getMessage());
        verify(repository, never()).save(any());
        verify(credenciais, never()).save(any());
        verify(eventos, never()).publishEvent(any());
    }

    @Test
    void deveGuardarSoOHashDaSenha() {
        when(repository.existsByEmailValor("ana@empresa.com")).thenReturn(false);
        when(repository.save(any(Colaborador.class))).thenAnswer(inv -> inv.getArgument(0));
        when(senhas.encode("segredo1")).thenReturn("hash-bcrypt");
        when(senhas.matches("segredo1", "hash-bcrypt")).thenReturn(true);

        service.criar(new ColaboradorRequestDTO("Ana", "ana@empresa.com", null, null, "segredo1"));

        var captor = ArgumentCaptor.forClass(CredencialColaborador.class);
        verify(credenciais).save(captor.capture());
        assertTrue(captor.getValue().confere("segredo1", senhas));
    }

    @Test
    void naoDeveCriarColaboradorComEmailInvalido() {
        assertThrows(IllegalArgumentException.class,
                () -> service.criar(new ColaboradorRequestDTO("Ana", "ana-sem-arroba", null, null, "segredo1")));
        verify(repository, never()).save(any());
    }
}
