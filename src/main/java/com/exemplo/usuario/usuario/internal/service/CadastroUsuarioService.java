package com.exemplo.usuario.usuario.internal.service;

import com.exemplo.usuario.assinatura.AssinaturaService;
import com.exemplo.usuario.usuario.MensalidadeConsulta;
import com.exemplo.usuario.usuario.UsuarioCriadoEvent;
import com.exemplo.usuario.usuario.dto.UsuarioResponseDTO;
import com.exemplo.usuario.usuario.internal.domain.Usuario;
import com.exemplo.usuario.usuario.internal.repository.UsuarioRepository;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

// Camada: SERVICE.
// Caso de uso de CRIACAO do perfil de aluno (cadastro unico com o colaborador), numa transacao:
// salva o usuario, cria a assinatura BASICA e publica UsuarioCriadoEvent.
// O modulo mensalidade escuta o evento e cria a mensalidade PAGA,
// sem que o usuario precise conhecer o modulo mensalidade.
@Service
public class CadastroUsuarioService {

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final AssinaturaService assinaturaService;
    private final MensalidadeConsulta mensalidadeConsulta;
    private final ApplicationEventPublisher eventos;
    private final UsuarioResponseMapper mapper;

    public CadastroUsuarioService(UsuarioRepository repository,
                                  PasswordEncoder passwordEncoder,
                                  AssinaturaService assinaturaService,
                                  MensalidadeConsulta mensalidadeConsulta,
                                  ApplicationEventPublisher eventos,
                                  UsuarioResponseMapper mapper) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.assinaturaService = assinaturaService;
        this.mensalidadeConsulta = mensalidadeConsulta;
        this.eventos = eventos;
        this.mapper = mapper;
    }

    // Cadastro unico: o perfil de aluno nasce com o MESMO id do colaborador
    // (ColaboradorCriadoEvent, ou no login de uma conta antiga sem perfil: ColaboradorEntrouEvent).
    // O login e feito pelo colaborador (JWT); a senha deste perfil nunca e usada, entao recebe
    // um valor aleatorio. Se o perfil ja existe, nada acontece.
    @Transactional
    public void criarParaColaborador(Long colaboradorId, String nome, String email) {
        if (repository.existsById(colaboradorId)) {
            return;
        }
        String senhaQueNuncaEUsada = passwordEncoder.encode(UUID.randomUUID().toString());
        Usuario salvo = repository.save(new Usuario(colaboradorId, nome, email, senhaQueNuncaEUsada));

        // Os outros modulos so precisam do id do usuario.
        assinaturaService.criarParaUsuario(colaboradorId);
        // O listener do modulo mensalidade roda aqui mesmo, na mesma transacao.
        eventos.publishEvent(new UsuarioCriadoEvent(colaboradorId));

        // Libera o acesso desde o cadastro e grava as flags atualizadas.
        salvo.validarAcessoPlataforma(mensalidadeConsulta.estaPaga(colaboradorId));
        repository.save(salvo);
    }
}
