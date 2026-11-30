package com.exemplo.usuario.recomendacao.internal.service;

public class RagIndisponivelException extends RuntimeException {
    public RagIndisponivelException(String message, Throwable cause) {
        super(message, cause);
    }
}
