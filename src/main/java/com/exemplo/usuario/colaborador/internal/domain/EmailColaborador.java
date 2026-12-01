package com.exemplo.usuario.colaborador.internal.domain;

import com.exemplo.usuario.shared.Texto;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.Objects;
import java.util.regex.Pattern;

// Value Object para o e-mail do colaborador: obrigatorio, minusculo e com formato valido.
// Mesma regra de formato do modulo usuario (que fica no internal de la e nao pode ser reusada aqui).
@Embeddable
public class EmailColaborador {

    private static final Pattern FORMATO = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    @Column(name = "email", nullable = false, unique = true)
    private String valor;

    protected EmailColaborador() {
    }

    public EmailColaborador(String valor) {
        String normalizado = Texto.obrigatorio(valor, "E-mail e obrigatorio").toLowerCase();
        if (!FORMATO.matcher(normalizado).matches()) {
            throw new IllegalArgumentException("E-mail invalido");
        }
        this.valor = normalizado;
    }

    public String getValor() {
        return valor;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof EmailColaborador that && Objects.equals(valor, that.valor);
    }

    @Override
    public int hashCode() {
        return Objects.hash(valor);
    }
}
