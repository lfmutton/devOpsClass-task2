package com.exemplo.usuario.recomendacao.internal.service;

import com.exemplo.usuario.recomendacao.internal.domain.AvaliacaoRag;
import com.exemplo.usuario.recomendacao.internal.domain.StatusAvaliacao;
import com.exemplo.usuario.recomendacao.internal.mensageria.AvaliacaoStatusMensagem;
import com.exemplo.usuario.recomendacao.internal.repository.AvaliacaoRagRepository;
import com.exemplo.usuario.shared.RecursoNaoEncontradoException;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Aplica o que chega em avaliacao.status (mesmo papel do AtualizacaoStatusService do treinamento).
// Mensagem repetida ou atrasada nao precisa de tabela de ids: a propria AvaliacaoRag ignora
// (CONCLUIDA de novo, ou EM_EXECUCAO depois de CONCLUIDA). PENDENTE tambem e ignorado:
// esse status so o core usa.
@Service
public class AtualizacaoAvaliacaoService {

    private final AvaliacaoRagRepository avaliacoes;

    public AtualizacaoAvaliacaoService(AvaliacaoRagRepository avaliacoes) {
        this.avaliacoes = avaliacoes;
    }

    // Devolve false quando o status foi ignorado (repetido ou atrasado).
    // Lanca IllegalArgumentException / RecursoNaoEncontradoException quando a mensagem
    // nao serve (o listener manda pra DLQ).
    @Transactional
    public boolean aplicar(AvaliacaoStatusMensagem msg) {
        StatusAvaliacao novo = validar(msg);
        AvaliacaoRag avaliacao = avaliacoes.findById(msg.avaliacaoId())
                .orElseThrow(RecursoNaoEncontradoException.com("Avaliacao " + msg.avaliacaoId() + " nao existe"));
        return avaliacao.atualizar(novo, msg.notas(), msg.erroLimitado(), Instant.now());
    }

    private static StatusAvaliacao validar(AvaliacaoStatusMensagem msg) {
        if (msg.id() == null || msg.avaliacaoId() == null || msg.status() == null) {
            throw new IllegalArgumentException("mensagem fora do contrato: faltou id, avaliacaoId ou status");
        }
        return StatusAvaliacao.valueOf(msg.status());
    }
}
