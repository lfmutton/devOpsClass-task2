package com.exemplo.usuario.documento.internal.service;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Configuracao da fila documento.publicado (RabbitMQ) e do conversor JSON das mensagens.
@Configuration
public class DocumentoMensageriaConfig {

    public static final String FILA = "documento.publicado";

    @Bean
    public Queue filaDocumentoPublicado() {
        return new Queue(FILA, true);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
