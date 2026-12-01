package com.exemplo.usuario.colaborador;

import com.exemplo.usuario.colaborador.dto.ColaboradorRequestDTO;
import com.exemplo.usuario.colaborador.dto.ColaboradorResponseDTO;
import com.exemplo.usuario.colaborador.internal.domain.Colaborador;
import com.exemplo.usuario.colaborador.internal.repository.ColaboradorRepository;
import com.exemplo.usuario.shared.RecursoNaoEncontradoException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Camada: SERVICE (API publica do modulo colaborador).
// Concentra as regras do cadastro e da consulta de colaboradores (RF01).
@Service
public class ColaboradorService {

    private final ColaboradorRepository repository;

    public ColaboradorService(ColaboradorRepository repository) {
        this.repository = repository;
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
        return toDTO(repository.save(colaborador));
    }

    private ColaboradorResponseDTO toDTO(Colaborador c) {
        return new ColaboradorResponseDTO(c.getId(), c.getNome(), c.getEmail(), c.getCargo(), c.getArea());
    }
}
