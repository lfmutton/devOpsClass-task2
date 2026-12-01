package com.exemplo.usuario.agente.internal.mensageria;

import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Mesmo padrao das filas de treinamento: duravel, exchange padrao e DLQ.
// Quem consumir tarefa.agente tem que declarar com os mesmos argumentos.
@Configuration
public class FilasAgente {

    public static final String TAREFA = "tarefa.agente";
    static final String TAREFA_DLQ = TAREFA + ".dlq";

    @Bean
    Declarables filasDeAgente() {
        return new Declarables(
                QueueBuilder.durable(TAREFA_DLQ).build(),
                QueueBuilder.durable(TAREFA)
                        .deadLetterExchange("")
                        .deadLetterRoutingKey(TAREFA_DLQ)
                        .build());
    }
}
