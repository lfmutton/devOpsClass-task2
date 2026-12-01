// Transactional outbox compartilhado (treinamento e agente publicam no RabbitMQ por aqui).
// Os modulos so usam a classe Outbox; o envio fica com o OutboxPublisher.
@NamedInterface("outbox")
package com.exemplo.usuario.shared.outbox;

import org.springframework.modulith.NamedInterface;
