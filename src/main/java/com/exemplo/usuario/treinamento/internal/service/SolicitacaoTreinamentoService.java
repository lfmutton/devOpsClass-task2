package com.exemplo.usuario.treinamento.internal.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import com.exemplo.usuario.shared.RecursoNaoEncontradoException;
import com.exemplo.usuario.shared.outbox.Outbox;
import com.exemplo.usuario.treinamento.internal.domain.SolicitacaoTreinamento;
import com.exemplo.usuario.treinamento.internal.dto.SolicitacaoTreinamentoResponseDTO;
import com.exemplo.usuario.treinamento.internal.mensageria.FilasTreinamento;
import com.exemplo.usuario.treinamento.internal.mensageria.TreinamentoSolicitadoMensagem;
import com.exemplo.usuario.treinamento.internal.repository.SolicitacaoTreinamentoRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SolicitacaoTreinamentoService {

    private final SolicitacaoTreinamentoRepository solicitacoes;
    private final Outbox outbox;

    public SolicitacaoTreinamentoService(SolicitacaoTreinamentoRepository solicitacoes, Outbox outbox) {
        this.solicitacoes = solicitacoes;
        this.outbox = outbox;
    }

    // Grava a solicitacao e a mensagem na mesma transacao. Nao fala com o RabbitMQ aqui,
    // entao funciona com o ml e ate com o broker fora do ar (RNF02).
    @Transactional
    public SolicitacaoTreinamentoResponseDTO solicitar(String datasetRef) {
        Instant agora = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        SolicitacaoTreinamento solicitacao = solicitacoes.save(new SolicitacaoTreinamento(datasetRef, agora));

        var mensagem = new TreinamentoSolicitadoMensagem(
                UUID.randomUUID(), solicitacao.getId(), solicitacao.getDatasetRef(), agora);
        outbox.registrar(mensagem.id(), FilasTreinamento.SOLICITADO, mensagem);

        return SolicitacaoTreinamentoResponseDTO.de(solicitacao);
    }

    @Transactional(readOnly = true)
    public SolicitacaoTreinamentoResponseDTO buscar(Long id) {
        return solicitacoes.findById(id)
                .map(SolicitacaoTreinamentoResponseDTO::de)
                .orElseThrow(RecursoNaoEncontradoException.com("Solicitacao de treinamento nao encontrada"));
    }
}
