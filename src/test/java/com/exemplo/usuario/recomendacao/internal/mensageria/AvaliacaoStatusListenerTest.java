package com.exemplo.usuario.recomendacao.internal.mensageria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.exemplo.usuario.recomendacao.internal.service.AtualizacaoAvaliacaoService;
import com.exemplo.usuario.shared.RecursoNaoEncontradoException;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.rabbitmq.client.Channel;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

@ExtendWith(MockitoExtension.class)
class AvaliacaoStatusListenerTest {

    private static final long TAG = 42L;

    // exemplo de contracts/mensagens/avaliacao.status.schema.json
    private static final String CONCLUIDA = """
            {"id":"7c2a3b4d-5e6f-4a7b-8c9d-0e1f2a3b4c5d","avaliacaoId":"1d2e3f4a-5b6c-4d7e-8f9a-0b1c2d3e4f5a",
             "status":"CONCLUIDA","notas":{"faithfulness":1.0,"answer_relevancy":0.79},"erro":null}""";

    @Mock
    private AtualizacaoAvaliacaoService atualizacao;

    @Mock
    private Channel channel;

    private AvaliacaoStatusListener listener;

    @BeforeEach
    void setUp() {
        listener = new AvaliacaoStatusListener(atualizacao, JsonMapper.builder().findAndAddModules().build());
    }

    private Message mensagem(String corpo) {
        MessageProperties props = new MessageProperties();
        props.setDeliveryTag(TAG);
        return new Message(corpo.getBytes(StandardCharsets.UTF_8), props);
    }

    @Test
    void leOContratoEDaAckDepoisDeGravar() throws Exception {
        listener.receber(mensagem(CONCLUIDA), channel);

        ArgumentCaptor<AvaliacaoStatusMensagem> lida = ArgumentCaptor.forClass(AvaliacaoStatusMensagem.class);
        verify(atualizacao).aplicar(lida.capture());
        assertThat(lida.getValue().status()).isEqualTo("CONCLUIDA");
        assertThat(lida.getValue().notas()).containsEntry("answer_relevancy", 0.79);
        verify(channel).basicAck(TAG, false);
        verify(channel, never()).basicNack(TAG, false, false);
    }

    @Test
    void jsonQuebradoVaiPraDlq() throws Exception {
        listener.receber(mensagem("{nao e json"), channel);

        verify(channel).basicNack(TAG, false, false);
        verify(channel, never()).basicAck(TAG, false);
    }

    @Test
    void avaliacaoInexistenteVaiPraDlq() throws Exception {
        doThrow(new RecursoNaoEncontradoException("nao existe")).when(atualizacao).aplicar(any());

        listener.receber(mensagem(CONCLUIDA), channel);

        verify(channel).basicNack(TAG, false, false);
    }
}
