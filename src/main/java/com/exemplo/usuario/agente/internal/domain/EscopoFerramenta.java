package com.exemplo.usuario.agente.internal.domain;

import java.util.Arrays;

// Escopos de contracts/core-ferramentas.yaml
public enum EscopoFerramenta {
    PERFIL_LER("ferramentas:perfil:ler"),
    RECOMENDACOES_LER("ferramentas:recomendacoes:ler"),
    LEMBRETES_ESCREVER("ferramentas:lembretes:escrever");

    private final String valor;

    EscopoFerramenta(String valor) {
        this.valor = valor;
    }

    public String valor() {
        return valor;
    }

    public static EscopoFerramenta de(String valor) {
        return Arrays.stream(values())
                .filter(e -> e.valor.equals(valor))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("escopo desconhecido: " + valor));
    }
}
