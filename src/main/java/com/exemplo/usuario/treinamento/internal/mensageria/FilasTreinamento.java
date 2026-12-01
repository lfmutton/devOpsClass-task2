package com.exemplo.usuario.treinamento.internal.mensageria;

import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// O core declara as filas tambem (nao so o ml): assim um pedido feito com o ml
// desligado, ou antes dele subir a primeira vez, fica guardado na fila (RNF02).
// Os argumentos tem que ser IGUAIS aos do ml-service (app/worker/topologia.py),
// senao o RabbitMQ recusa a declaracao com PRECONDITION_FAILED.
// Tudo pela exchange padrao (""), routing key = nome da fila.
@Configuration
@EnableScheduling
public class FilasTreinamento {

    public static final String SOLICITADO = "treinamento.solicitado";
    public static final String STATUS = "treinamento.status";

    static String dlq(String fila) {
        return fila + ".dlq";
    }

    @Bean
    Declarables filasDeTreinamento() {
        return new Declarables(
                QueueBuilder.durable(dlq(SOLICITADO)).build(),
                QueueBuilder.durable(SOLICITADO)
                        .deadLetterExchange("")
                        .deadLetterRoutingKey(dlq(SOLICITADO))
                        .build(),
                QueueBuilder.durable(dlq(STATUS)).build(),
                QueueBuilder.durable(STATUS)
                        .deadLetterExchange("")
                        .deadLetterRoutingKey(dlq(STATUS))
                        .build());
    }
}
