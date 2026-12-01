package com.exemplo.usuario.colaborador.internal.domain;

import com.exemplo.usuario.shared.Texto;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.Objects;

// Value Object para o nome do colaborador.
@Embeddable
public class NomeColaborador {

    @Column(name = "nome", nullable = false, length = 150)
    private String valor;

    protected NomeColaborador() {
    }

    public NomeColaborador(String valor) {
        this.valor = Texto.obrigatorio(valor, "Nome e obrigatorio");
    }

    public String getValor() {
        return valor;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof NomeColaborador that && Objects.equals(valor, that.valor);
    }

    @Override
    public int hashCode() {
        return Objects.hash(valor);
    }
}
