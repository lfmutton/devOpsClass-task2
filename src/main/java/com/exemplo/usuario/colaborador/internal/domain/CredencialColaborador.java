package com.exemplo.usuario.colaborador.internal.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.springframework.security.crypto.password.PasswordEncoder;

// Camada: DOMINIO (interna do modulo colaborador).
// Senha do colaborador, guardada so como hash (BCrypt) e numa tabela separada do cadastro:
// listar ou consultar colaboradores nunca carrega a senha.
@Entity
@Table(name = "credenciais_colaborador")
public class CredencialColaborador {

    @Id
    @Column(name = "colaborador_id")
    private Long colaboradorId;

    @Column(name = "senha_hash", nullable = false, length = 100)
    private String senhaHash;

    protected CredencialColaborador() {
    }

    public CredencialColaborador(Long colaboradorId, String senhaHash) {
        this.colaboradorId = colaboradorId;
        this.senhaHash = senhaHash;
    }

    public boolean confere(String senha, PasswordEncoder senhas) {
        return senhas.matches(senha, senhaHash);
    }
}
