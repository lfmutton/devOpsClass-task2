package com.exemplo.usuario.classificacao;

import java.util.List;

// Classifica o nivel do colaborador pelas respostas da avaliacao (chama o ml-service).
//
// Nunca lanca erro por causa do ml: se ele estiver fora, lento (> timeout) ou com o
// circuito aberto, devolve ResultadoClassificacao com disponivel = false. Quem chama
// grava a avaliacao e classifica depois.
// So lanca ClassificacaoRecusadaException quando o ml responde 400 (pedido invalido).
public interface ClassificacaoClient {

    ResultadoClassificacao classificar(Long colaboradorId, List<RespostaAvaliacao> respostas);
}
