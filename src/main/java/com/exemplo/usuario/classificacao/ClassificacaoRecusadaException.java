package com.exemplo.usuario.classificacao;

// O ml respondeu 400: o pedido esta errado (ex.: resposta fora de 0 a 5).
// Nao e falha do ml, entao nao conta pro circuit breaker e nao cai no fallback.
public class ClassificacaoRecusadaException extends IllegalArgumentException {

    public ClassificacaoRecusadaException(String mensagem) {
        super(mensagem);
    }
}
