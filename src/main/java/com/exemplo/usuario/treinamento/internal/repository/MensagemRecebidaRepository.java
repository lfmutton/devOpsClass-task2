package com.exemplo.usuario.treinamento.internal.repository;

import com.exemplo.usuario.treinamento.internal.domain.MensagemRecebida;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MensagemRecebidaRepository extends JpaRepository<MensagemRecebida, String> {
}
