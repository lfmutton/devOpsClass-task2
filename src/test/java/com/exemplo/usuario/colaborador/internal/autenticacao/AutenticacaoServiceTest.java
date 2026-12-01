package com.exemplo.usuario.colaborador.internal.autenticacao;

import com.exemplo.usuario.colaborador.ColaboradorEntrouEvent;
import com.exemplo.usuario.colaborador.internal.domain.Colaborador;
import com.exemplo.usuario.colaborador.internal.domain.CredencialColaborador;
import com.exemplo.usuario.colaborador.internal.repository.ColaboradorRepository;
import com.exemplo.usuario.colaborador.internal.repository.CredencialColaboradorRepository;
import com.exemplo.usuario.shared.TokenUsuario;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AutenticacaoServiceTest {

    private static final String SEGREDO = "segredo-de-teste-com-mais-de-32-caracteres";

    @Mock
    private ColaboradorRepository colaboradores;

    @Mock
    private CredencialColaboradorRepository credenciais;

    @Mock
    private ApplicationEventPublisher eventos;

    private final PasswordEncoder senhas = new BCryptPasswordEncoder(4);
    private final TokenUsuario tokens = new TokenUsuario(SEGREDO, Duration.ofHours(8));
    private AutenticacaoService service;
    private Colaborador ana;

    @BeforeEach
    void setUp() {
        service = new AutenticacaoService(colaboradores, credenciais, senhas, tokens, eventos);
        ana = new Colaborador("Ana", "ana@empresa.com", null, null);
        ReflectionTestUtils.setField(ana, "id", 7L);
    }

    private void anaTemSenha(String senha) {
        when(colaboradores.findByEmailValor("ana@empresa.com")).thenReturn(Optional.of(ana));
        when(credenciais.findById(7L)).thenReturn(Optional.of(new CredencialColaborador(7L, senhas.encode(senha))));
    }

    @Test
    void senhaCertaDevolveJwtComOIdENome() {
        anaTemSenha("segredo1");

        SessaoDTO sessao = service.entrar(new LoginRequestDTO(" Ana@Empresa.com ", "segredo1"));

        assertThat(sessao.colaboradorId()).isEqualTo(7L);
        assertThat(sessao.nome()).isEqualTo("Ana");
        var jwt = tokens.decoder().decode(sessao.token());
        assertThat(jwt.getSubject()).isEqualTo("7");
        assertThat(jwt.getClaimAsString("nome")).isEqualTo("Ana");
        assertThat(jwt.getExpiresAt()).isEqualTo(sessao.expiraEm());
        // garante o perfil de aluno (conta antiga, de antes do cadastro unico)
        verify(eventos).publishEvent(new ColaboradorEntrouEvent(7L, "Ana", "ana@empresa.com"));
    }

    @Test
    void senhaErradaDa401() {
        anaTemSenha("segredo1");

        assertThatThrownBy(() -> service.entrar(new LoginRequestDTO("ana@empresa.com", "outra-senha")))
                .isInstanceOf(CredenciaisInvalidasException.class)
                .hasMessage("E-mail ou senha invalidos");
        verify(eventos, never()).publishEvent(any());
    }

    @Test
    void emailSemContaDaOMesmoErro() {
        when(colaboradores.findByEmailValor("ninguem@empresa.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.entrar(new LoginRequestDTO("ninguem@empresa.com", "segredo1")))
                .isInstanceOf(CredenciaisInvalidasException.class)
                .hasMessage("E-mail ou senha invalidos");
    }

    @Test
    void colaboradorSemSenhaCadastradaNaoEntra() {
        when(colaboradores.findByEmailValor("ana@empresa.com")).thenReturn(Optional.of(ana));
        when(credenciais.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.entrar(new LoginRequestDTO("ana@empresa.com", "segredo1")))
                .isInstanceOf(CredenciaisInvalidasException.class);
    }
}
