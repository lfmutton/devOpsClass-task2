// Modulo CLASSIFICACAO: cliente do ml-service (POST /classificacoes, contracts/ml-api.yaml).
// API publica: ClassificacaoClient, RespostaAvaliacao, ResultadoClassificacao e
// ClassificacaoRecusadaException. O modulo avaliacao (pessoa 1) usa so isso.
// A implementacao HTTP com timeout, circuit breaker e fallback fica em internal.
// Dependencias permitidas: shared.
package com.exemplo.usuario.classificacao;
