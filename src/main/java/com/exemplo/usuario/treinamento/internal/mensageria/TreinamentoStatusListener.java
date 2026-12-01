package com.exemplo.usuario.treinamento.internal.mensageria;

import java.io.IOException;

import com.exemplo.usuario.treinamento.internal.service.AtualizacaoStatusService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

// Consome treinamento.status com ack manual (spring.rabbitmq.listener.simple.acknowledge-mode=manual).
// ack so depois do commit da atualizacao; qualquer problema -> nack sem requeue -> treinamento.status.dlq
@Component
public class TreinamentoStatusListener {

    private static final Logger log = LoggerFactory.getLogger(TreinamentoStatusListener.class);

    private final AtualizacaoStatusService atualizacao;
    private final ObjectMapper json;

    public TreinamentoStatusListener(AtualizacaoStatusService atualizacao, ObjectMapper json) {
        this.atualizacao = atualizacao;
        this.json = json;
    }

    @RabbitListener(queues = FilasTreinamento.STATUS)
    public void receber(Message message, Channel channel) throws IOException {
        long tag = message.getMessageProperties().getDeliveryTag();
        try {
            TreinamentoStatusMensagem status = json.readValue(message.getBody(), TreinamentoStatusMensagem.class);
            atualizacao.aplicar(status);
            channel.basicAck(tag, false);
        } catch (Exception e) {
            log.error("mensagem de treinamento.status rejeitada, indo pra DLQ: {}", e.getMessage());
            channel.basicNack(tag, false, false);
        }
    }
}
