package com.exemplo.usuario.classificacao;

// disponivel = true: nivel, confianca e modeloVersao vieram do ml.
// disponivel = false: fallback (ml fora, timeout ou circuito aberto); motivo explica.
public record ResultadoClassificacao(
        boolean disponivel,
        String nivel,
        Double confianca,
        String modeloVersao,
        String motivo) {

    public static ResultadoClassificacao classificado(String nivel, Double confianca, String modeloVersao) {
        return new ResultadoClassificacao(true, nivel, confianca, modeloVersao, null);
    }

    public static ResultadoClassificacao indisponivel(String motivo) {
        return new ResultadoClassificacao(false, null, null, null, motivo);
    }
}
