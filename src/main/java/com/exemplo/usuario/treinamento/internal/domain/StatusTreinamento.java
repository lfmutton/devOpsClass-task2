package com.exemplo.usuario.treinamento.internal.domain;

// PENDENTE e so do core (pedido gravado, ml ainda nao pegou).
// Os outros vem do ml pela fila treinamento.status.
public enum StatusTreinamento {
    PENDENTE(0),
    EM_EXECUCAO(1),
    CONCLUIDO(2),
    FALHOU(2);

    private final int etapa;

    StatusTreinamento(int etapa) {
        this.etapa = etapa;
    }

    public boolean finalizado() {
        return etapa == 2;
    }

    // as mensagens podem chegar fora de ordem (ex.: EM_EXECUCAO depois de CONCLUIDO)
    public boolean podeIrPara(StatusTreinamento novo) {
        return !finalizado() && novo.etapa > etapa;
    }
}
