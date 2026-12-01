package com.exemplo.usuario.agente.internal.seguranca;

// Vira 403 no FerramentasRestController.
public class AcessoAgenteNegadoException extends RuntimeException {

    public AcessoAgenteNegadoException(String motivo) {
        super(motivo);
    }
}
