package com.exemplo.usuario.colaborador.internal.autenticacao;

// E-mail ou senha errados no login. O controller transforma em 401.
public class CredenciaisInvalidasException extends RuntimeException {

    public CredenciaisInvalidasException() {
        super("E-mail ou senha invalidos");
    }
}
