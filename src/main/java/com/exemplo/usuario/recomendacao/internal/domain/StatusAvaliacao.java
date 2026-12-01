package com.exemplo.usuario.recomendacao.internal.domain;

// PENDENTE e so do core (pedido gravado, o rag-evaluation ainda nao pegou).
// Os outros vem do rag-evaluation pela fila avaliacao.status (mesmo padrao do treinamento).
public enum StatusAvaliacao {
    PENDENTE(0),
    EM_EXECUCAO(1),
    CONCLUIDA(2),
    FALHOU(2);

    private final int etapa;

    StatusAvaliacao(int etapa) {
        this.etapa = etapa;
    }

    // as mensagens podem chegar fora de ordem ou repetidas (ex.: EM_EXECUCAO depois de CONCLUIDA)
    public boolean podeIrPara(StatusAvaliacao novo) {
        return etapa < 2 && novo.etapa > etapa;
    }
}
