package com.exemplo.usuario.recomendacao.internal.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.exemplo.usuario.recomendacao.internal.domain.AvaliacaoRag;
import com.exemplo.usuario.recomendacao.internal.domain.StatusAvaliacao;
import com.exemplo.usuario.recomendacao.internal.dto.AvaliacaoRagDTO;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

// Garante que as notas (mapa) sao gravadas como JSON e relidas, inclusive nota null.
@DataJpaTest
@ActiveProfiles("h2")
class AvaliacaoRagRepositoryTest {

    @Autowired
    private AvaliacaoRagRepository repository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void gravaERelerAsNotasComoMapa() {
        UUID id = UUID.randomUUID();
        AvaliacaoRag avaliacao = new AvaliacaoRag(id, 7L, "", Instant.now());
        Map<String, Double> notas = new HashMap<>();
        notas.put("faithfulness", 1.0);
        notas.put("answer_relevancy", null);
        avaliacao.atualizar(StatusAvaliacao.CONCLUIDA, notas, null, Instant.now());
        repository.save(avaliacao);
        entityManager.flush();
        entityManager.clear();

        AvaliacaoRagDTO relida = repository.findById(id).orElseThrow().paraDTO();

        assertThat(relida.status()).isEqualTo(StatusAvaliacao.CONCLUIDA);
        assertThat(relida.notas()).containsEntry("faithfulness", 1.0).containsEntry("answer_relevancy", null);
    }

    @Test
    void listaAsMaisRecentesPrimeiro() {
        Instant agora = Instant.now();
        repository.save(new AvaliacaoRag(UUID.randomUUID(), 1L, "", agora.minusSeconds(60)));
        repository.save(new AvaliacaoRag(UUID.randomUUID(), 2L, "", agora));

        assertThat(repository.findTop50ByOrderBySolicitadaEmDesc())
                .extracting(a -> a.paraDTO().traceId())
                .containsExactly(2L, 1L);
    }
}
