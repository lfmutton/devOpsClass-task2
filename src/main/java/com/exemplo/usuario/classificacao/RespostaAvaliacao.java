package com.exemplo.usuario.classificacao;

// Uma resposta da avaliacao de competencias. valor vai de 0 a 5 (ml-api.yaml).
public record RespostaAvaliacao(String competencia, int valor) {
}
