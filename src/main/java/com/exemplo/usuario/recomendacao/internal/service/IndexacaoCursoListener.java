package com.exemplo.usuario.recomendacao.internal.service;

import com.exemplo.usuario.curso.CursoCriadoEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

// Reage ao cadastro de um curso indexando-o no RAG (pgvector).
// @TransactionalEventListener roda DEPOIS do commit do cadastro:
// - so indexa cursos que realmente foram salvos (se o cadastro der rollback, nao indexa);
// - se o Gemini estiver fora do ar, o curso continua cadastrado.
//   Nesse caso, basta chamar POST /api/recomendacoes/indexacao depois.
@Component
@Profile("postgres")
@ConditionalOnProperty(name = "plataforma.rag.habilitado", havingValue = "true", matchIfMissing = true)
public class IndexacaoCursoListener {

    private static final Logger log = LoggerFactory.getLogger(IndexacaoCursoListener.class);

    private final IndexacaoCursosService indexacao;

    public IndexacaoCursoListener(IndexacaoCursosService indexacao) {
        this.indexacao = indexacao;
    }

    @TransactionalEventListener
    public void aoCriarCurso(CursoCriadoEvent evento) {
        try {
            indexacao.indexar(evento.curso());
        } catch (RuntimeException e) {
            log.warn("Curso {} nao foi indexado no RAG; use POST /api/recomendacoes/indexacao: {}",
                    evento.curso().id(), e.getMessage());
        }
    }
}