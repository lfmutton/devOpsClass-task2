package com.exemplo.usuario.colaborador;

// Lancada ao cadastrar um colaborador com um e-mail que ja existe.
// O controller do modulo transforma em 409 Conflict.
public class ColaboradorJaCadastradoException extends RuntimeException {

    public ColaboradorJaCadastradoException(String email) {
        super("Ja existe colaborador com o e-mail " + email);
    }
}
