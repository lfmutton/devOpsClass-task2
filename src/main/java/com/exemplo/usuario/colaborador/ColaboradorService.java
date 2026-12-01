package com.exemplo.usuario.colaborador;

import com.exemplo.usuario.colaborador.dto.ColaboradorRequestDTO;
import com.exemplo.usuario.colaborador.dto.ColaboradorResponseDTO;
import com.exemplo.usuario.colaborador.internal.domain.Colaborador;
import com.exemplo.usuario.colaborador.internal.domain.CredencialColaborador;
import com.exemplo.usuario.colaborador.internal.repository.ColaboradorRepository;
import com.exemplo.usuario.colaborador.internal.repository.CredencialColaboradorRepository;
import com.exemplo.usuario.shared.RecursoNaoEncontradoException;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Camada: SERVICE (API publica do modulo colaborador).
// Concentra as regras do cadastro e da consulta de colaboradores (RF01).
@Service
public class ColaboradorService {

    private final ColaboradorRepository repository;
    private final CredencialColaboradorRepository credenciais;
    private final PasswordEncoder senhas;
    private final ApplicationEventPublisher eventos;

    public ColaboradorService(ColaboradorRepository repository, CredencialColaboradorRepository credenciais,
                              PasswordEncoder senhas, ApplicationEventPublisher eventos) {
        this.repository = repository;
        this.credenciais = credenciais;
        this.senhas = senhas;
        this.eventos = eventos;
    }

    @Transactional(readOnly = true)
    public List<ColaboradorResponseDTO> listarTodos() {
        return repository.findAll().stream().map(this::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public ColaboradorResponseDTO buscarPorId(Long id) {
        return repository.findById(id)
                .map(this::toDTO)
                .orElseThrow(RecursoNaoEncontradoException.com("Colaborador nao encontrado"));
    }

    @Transactional
    public ColaboradorResponseDTO criar(ColaboradorRequestDTO dto) {
        // A entidade valida e normaliza os dados (Value Objects) antes da checagem de duplicidade,
        // assim "Ana@Empresa.com " e "ana@empresa.com" sao o mesmo e-mail.
        Colaborador colaborador = new Colaborador(dto.nome(), dto.email(), dto.cargo(), dto.area());
        if (repository.existsByEmailValor(colaborador.getEmail())) {
            throw new ColaboradorJaCadastradoException(colaborador.getEmail());
        }
        Colaborador salvo = repository.save(colaborador);
        // a senha vai so como hash BCrypt, numa tabela propria (CredencialColaborador)
        credenciais.save(new CredencialColaborador(salvo.getId(), senhas.encode(dto.senha())));
        // cadastro unico: o modulo usuario cria o perfil de aluno (matriculas) na mesma transacao
        eventos.publishEvent(new ColaboradorCriadoEvent(salvo.getId(), salvo.getNome(), salvo.getEmail()));
        return toDTO(salvo);
    }

    private ColaboradorResponseDTO toDTO(Colaborador c) {
        return new ColaboradorResponseDTO(c.getId(), c.getNome(), c.getEmail(), c.getCargo(), c.getArea());
    }
}
