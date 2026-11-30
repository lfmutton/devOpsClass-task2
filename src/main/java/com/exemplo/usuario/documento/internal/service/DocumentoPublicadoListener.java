package com.exemplo.usuario.documento.internal.service;

import com.exemplo.usuario.documento.DocumentoPublicadoEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.UUID;

// Publica na fila documento.publicado, somente depois do commit (o RAG so ve documentos gravados).
// Falha do broker nao desfaz o cadastro: apenas e registrada no log.
@Component
public class DocumentoPublicadoListener {

    private static final Logger log = LoggerFactory.getLogger(DocumentoPublicadoListener.class);

    private final RabbitTemplate rabbitTemplate;
    private final String baseUrl;

    public DocumentoPublicadoListener(RabbitTemplate rabbitTemplate,
                                      @Value("${documento.base-url:http://core:8080}") String baseUrl) {
        this.rabbitTemplate = rabbitTemplate;
        this.baseUrl = baseUrl;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void aoPublicar(DocumentoPublicadoEvent evento) {
        var mensagem = new DocumentoPublicadoMensagem(
                UUID.randomUUID().toString(),
                evento.documentoId(),
                baseUrl + "/api/documentos/" + evento.documentoId() + "/conteudo",
                evento.titulo(),
                evento.cursoId());
        try {
            rabbitTemplate.convertAndSend(DocumentoMensageriaConfig.FILA, mensagem);
        } catch (AmqpException e) {
            log.error("Falha ao publicar documento {} na fila {}", evento.documentoId(),
                    DocumentoMensageriaConfig.FILA, e);
        }
    }
}
