package com.exemplo.usuario.usuario.internal.service;

import com.exemplo.usuario.assinatura.AssinaturaService;
import com.exemplo.usuario.usuario.MensalidadeConsulta;
import com.exemplo.usuario.usuario.UsuarioCriadoEvent;
import com.exemplo.usuario.usuario.internal.domain.Usuario;
import com.exemplo.usuario.usuario.internal.repository.UsuarioRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CadastroUsuarioServiceTest {

    @Mock
    private UsuarioRepository repository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AssinaturaService assinaturaService;

    @Mock
    private MensalidadeConsulta mensalidadeConsulta;

    @Mock
    private ApplicationEventPublisher eventos;

    private CadastroUsuarioService service;

    @BeforeEach
    void setUp() {
        var mapper = new UsuarioResponseMapper(assinaturaService, mensalidadeConsulta);
        service = new CadastroUsuarioService(repository, passwordEncoder, assinaturaService,
                mensalidadeConsulta, eventos, mapper);
    }

    @Test
    void colaboradorNovoGanhaPerfilDeAlunoComOMesmoId() {
        // DADO
        when(repository.existsById(7L)).thenReturn(false);
        when(passwordEncoder.encode(any())).thenReturn("hash-aleatorio");
        var capturado = new Usuario[1];
        when(repository.save(any(Usuario.class))).thenAnswer(inv -> {
            capturado[0] = inv.getArgument(0);
            return capturado[0];
        });
        when(mensalidadeConsulta.estaPaga(7L)).thenReturn(true);

        // QUANDO
        service.criarParaColaborador(7L, "Ana", "ana@empresa.com");

        // ENTAO
        // Primeiro salva o usuario, depois cria a assinatura e publica o evento
        // que o modulo mensalidade usa para criar a mensalidade PAGA.
        InOrder ordem = inOrder(repository, assinaturaService, eventos, mensalidadeConsulta);
        ordem.verify(repository).save(any(Usuario.class));
        ordem.verify(assinaturaService).criarParaUsuario(7L);
        ordem.verify(eventos).publishEvent(new UsuarioCriadoEvent(7L));
        ordem.verify(mensalidadeConsulta).estaPaga(7L);

        assertEquals(7L, capturado[0].getId());
        assertEquals("ana@empresa.com", capturado[0].getPerfil().getEmail());
        assertEquals("hash-aleatorio", capturado[0].getPerfil().getSenha());
        assertTrue(capturado[0].getAcesso().temAcessoAoCurso());
        assertFalse(capturado[0].getAcesso().isPlataformaCongelada());
    }

    @Test
    void perfilJaExistenteNaoDuplica() {
        // login de conta que ja tem perfil chama de novo: nada muda
        when(repository.existsById(7L)).thenReturn(true);

        service.criarParaColaborador(7L, "Ana", "ana@empresa.com");

        verify(repository, never()).save(any());
        verifyNoInteractions(passwordEncoder, assinaturaService, mensalidadeConsulta, eventos);
    }
}
