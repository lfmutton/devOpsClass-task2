// Modulo TREINAMENTO (RF05).
// Recebe a solicitacao de treinamento do modelo de ML, responde 202 e manda o pedido
// pro ml-service pela fila treinamento.solicitado (transactional outbox).
// O status volta pela fila treinamento.status.
// Nao expoe nada para os outros modulos. Dependencias permitidas: shared.
package com.exemplo.usuario.treinamento;
