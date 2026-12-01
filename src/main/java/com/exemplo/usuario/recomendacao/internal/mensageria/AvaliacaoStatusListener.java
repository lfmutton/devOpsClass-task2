package com.exemplo.usuario.recomendacao.internal.mensageria;

import com.exemplo.usuario.recomendacao.internal.service.AtualizacaoAvaliacaoService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

// Consome avaliacao.status com ack manual (spring.rabbitmq.listener.simple.acknowledge-mode=manual),
// igual ao TreinamentoStatusListener: ack so depois de gravar; qualquer problema ->
// nack sem requeue -> avaliacao.status.dlq.
@Component
public class AvaliacaoStatusListener {

    private static final Logger log = LoggerFactory.getLogger(AvaliacaoStatusListener.class);

    private final AtualizacaoAvaliacaoService atualizacao;
    private final ObjectMapper json;

    public AvaliacaoStatusListener(AtualizacaoAvaliacaoService atualizacao, ObjectMapper json) {
        this.atualizacao = atualizacao;
        this.json = json;
    }

    @RabbitListener(queues = FilasAvaliacao.STATUS)
    public void receber(Message message, Channel channel) throws IOException {
        long tag = message.getMessageProperties().getDeliveryTag();
        try {
            AvaliacaoStatusMensagem msg = json.readValue(message.getBody(), AvaliacaoStatusMensagem.class);
            if (!atualizacao.aplicar(msg)) {
                log.info("avaliacao {}: status {} ignorado (repetido ou atrasado)", msg.avaliacaoId(), msg.status());
            }
            channel.basicAck(tag, false);
        } catch (Exception e) {
            log.error("mensagem de avaliacao.status rejeitada, indo pra DLQ: {}", e.getMessage());
            channel.basicNack(tag, false, false);
        }
    }
}
