package com.exemplo.usuario.recomendacao.internal.service;

import java.util.List;

// Formato que o Gemini deve devolver. O Spring AI converte o JSON nesse record.
// O Gemini so SUGERE: o que vale e o que passar pelo ValidadorRecomendacao.
public record RespostaGemini(List<Sugestao> cursos) {

    public record Sugestao(Long cursoId, String motivo) {
    }
}