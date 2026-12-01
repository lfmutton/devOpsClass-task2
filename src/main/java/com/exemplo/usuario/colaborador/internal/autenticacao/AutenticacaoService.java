package com.exemplo.usuario.colaborador.internal.autenticacao;

import com.exemplo.usuario.colaborador.ColaboradorEntrouEvent;
import com.exemplo.usuario.colaborador.internal.domain.Colaborador;
import com.exemplo.usuario.colaborador.internal.repository.ColaboradorRepository;
import com.exemplo.usuario.colaborador.internal.repository.CredencialColaboradorRepository;
import com.exemplo.usuario.shared.TokenUsuario;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

// Login da home (RF01): confere e-mail e senha e devolve o JWT da sessao.
// E-mail inexistente e senha errada dao o mesmo erro, para nao revelar quem tem conta.
@Service
public class AutenticacaoService {

    private final ColaboradorRepository colaboradores;
    private final CredencialColaboradorRepository credenciais;
    private final PasswordEncoder senhas;
    private final TokenUsuario tokens;
    private final ApplicationEventPublisher eventos;

    public AutenticacaoService(ColaboradorRepository colaboradores, CredencialColaboradorRepository credenciais,
                               PasswordEncoder senhas, TokenUsuario tokens, ApplicationEventPublisher eventos) {
        this.colaboradores = colaboradores;
        this.credenciais = credenciais;
        this.senhas = senhas;
        this.tokens = tokens;
        this.eventos = eventos;
    }

    // nao e readOnly: o listener do modulo usuario pode criar o perfil de aluno (conta antiga)
    @Transactional
    public SessaoDTO entrar(LoginRequestDTO login) {
        Colaborador colaborador = colaboradores.findByEmailValor(login.email().trim().toLowerCase(Locale.ROOT))
                .filter(c -> senhaConfere(c.getId(), login.senha()))
                .orElseThrow(CredenciaisInvalidasException::new);
        eventos.publishEvent(new ColaboradorEntrouEvent(
                colaborador.getId(), colaborador.getNome(), colaborador.getEmail()));
        TokenUsuario.Emitido token = tokens.emitir(
                String.valueOf(colaborador.getId()), colaborador.getNome(), Instant.now());
        return new SessaoDTO(token.token(), token.expiraEm(), colaborador.getId(), colaborador.getNome());
    }

    private boolean senhaConfere(Long colaboradorId, String senha) {
        return credenciais.findById(colaboradorId)
                .filter(credencial -> credencial.confere(senha, senhas))
                .isPresent();
    }
}
