package com.exemplo.usuario.colaborador.internal.repository;

import com.exemplo.usuario.colaborador.internal.domain.Colaborador;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Teste de integracao com banco H2 em memoria: mapeamento da tabela "colaboradores"
// e a consulta derivada existsByEmailValor (campo dentro do @Embedded).
@DataJpaTest
@ActiveProfiles("h2")
class ColaboradorRepositoryTest {

    @Autowired
    private ColaboradorRepository repository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void deveSalvarERelerColaborador() {
        Long id = repository.save(new Colaborador(" Ana ", "Ana@Empresa.com", "Analista", null)).getId();
        entityManager.flush();
        entityManager.clear();

        var relido = repository.findById(id).orElseThrow();

        assertEquals("Ana", relido.getNome());
        assertEquals("ana@empresa.com", relido.getEmail());
        assertEquals("Analista", relido.getCargo());
        assertNull(relido.getArea());
    }

    @Test
    void deveDizerSeOEmailJaExiste() {
        repository.save(new Colaborador("Ana", "ana@empresa.com", null, null));
        entityManager.flush();

        assertTrue(repository.existsByEmailValor("ana@empresa.com"));
        assertFalse(repository.existsByEmailValor("bia@empresa.com"));
    }
}
