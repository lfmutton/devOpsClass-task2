package com.exemplo.usuario.recomendacao.internal.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.exemplo.usuario.recomendacao.internal.domain.RagTrace;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

// Teste de integracao com banco H2 em memoria.
// Garante que a lista de contextos e gravada como JSON e relida como lista.
@DataJpaTest
@ActiveProfiles("h2")
class RagTraceRepositoryTest {

    @Autowired
    private RagTraceRepository repository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void deveSalvarERelerOsContextosComoLista() {
        Long id = repository.save(new RagTrace("Nivel INICIANTE. Competencias: sql",
                List.of("Curso: SQL Avancado", "Curso: Docker na Pratica"), "Curso: SQL Avancado")).getId();
        // Forca a ida ao banco e a releitura (senao o JPA devolve o objeto da memoria).
        entityManager.flush();
        entityManager.clear();

        RagTrace relido = repository.findById(id).orElseThrow();

        assertThat(relido.getContextos()).containsExactly("Curso: SQL Avancado", "Curso: Docker na Pratica");
        assertThat(relido.getCriadoEm()).isNotNull();
    }

    @Test
    void listaOsMaisRecentesPrimeiro() {
        repository.save(new RagTrace("primeira", List.of("ctx"), "r1"));
        repository.save(new RagTrace("segunda", List.of("ctx"), "r2"));

        assertThat(repository.findTop20ByOrderByIdDesc())
                .extracting(RagTrace::getPergunta)
                .containsExactly("segunda", "primeira");
    }
}