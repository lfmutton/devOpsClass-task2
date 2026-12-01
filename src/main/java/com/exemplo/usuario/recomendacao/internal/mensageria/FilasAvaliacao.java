package com.exemplo.usuario.recomendacao.internal.mensageria;

import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Filas da avaliacao RAGAS (mesmo padrao do FilasTreinamento).
// O core declara tambem (nao so o rag-evaluation): assim um pedido feito com o
// rag-evaluation desligado fica guardado na fila e roda quando ele subir.
// Os argumentos tem que ser IGUAIS aos do rag-evaluation (worker/topologia.py),
// senao o RabbitMQ recusa a declaracao com PRECONDITION_FAILED.
// As filas de retry (avaliacao.solicitada.retry.N) sao do rag-evaluation, como no ml.
@Configuration
public class FilasAvaliacao {

    public static final String SOLICITADA = "avaliacao.solicitada";
    public static final String STATUS = "avaliacao.status";

    static String dlq(String fila) {
        return fila + ".dlq";
    }

    @Bean
    Declarables filasDeAvaliacao() {
        return new Declarables(
                QueueBuilder.durable(dlq(SOLICITADA)).build(),
                QueueBuilder.durable(SOLICITADA)
                        .deadLetterExchange("")
                        .deadLetterRoutingKey(dlq(SOLICITADA))
                        .build(),
                QueueBuilder.durable(dlq(STATUS)).build(),
                QueueBuilder.durable(STATUS)
                        .deadLetterExchange("")
                        .deadLetterRoutingKey(dlq(STATUS))
                        .build());
    }
}
