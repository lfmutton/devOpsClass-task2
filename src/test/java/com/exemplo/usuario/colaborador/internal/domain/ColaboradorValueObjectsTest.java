package com.exemplo.usuario.colaborador.internal.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Testes dos Value Objects e da entidade do modulo colaborador.
class ColaboradorValueObjectsTest {

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void nomeDeveSerObrigatorio(String valor) {
        var erro = assertThrows(IllegalArgumentException.class, () -> new NomeColaborador(valor));
        assertEquals("Nome e obrigatorio", erro.getMessage());
    }

    @Test
    void nomeDeveRemoverEspacosNasPontas() {
        assertEquals("Ana Souza", new NomeColaborador("  Ana Souza ").getValor());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void emailDeveSerObrigatorio(String valor) {
        var erro = assertThrows(IllegalArgumentException.class, () -> new EmailColaborador(valor));
        assertEquals("E-mail e obrigatorio", erro.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"ana", "ana@", "@empresa.com", "ana@empresa", "ana empresa@x.com"})
    void emailComFormatoInvalidoERejeitado(String valor) {
        var erro = assertThrows(IllegalArgumentException.class, () -> new EmailColaborador(valor));
        assertEquals("E-mail invalido", erro.getMessage());
    }

    @Test
    void emailDeveFicarMinusculoESemEspacos() {
        assertEquals("ana@empresa.com", new EmailColaborador("  Ana@Empresa.COM ").getValor());
    }

    @Test
    void valueObjectsComparamPeloValor() {
        assertEquals(new EmailColaborador("ana@empresa.com"), new EmailColaborador("ANA@empresa.com"));
        assertEquals(new NomeColaborador("Ana"), new NomeColaborador(" Ana "));
        assertEquals(new NomeColaborador("Ana").hashCode(), new NomeColaborador("Ana").hashCode());
        assertNotEquals(new NomeColaborador("Ana"), new NomeColaborador("Bia"));
        assertNotEquals(new EmailColaborador("ana@empresa.com"), "ana@empresa.com");
    }

    @Test
    void colaboradorNormalizaOsCamposOpcionais() {
        var colaborador = new Colaborador(" Ana ", "Ana@Empresa.com", "  Analista ", null);

        assertEquals("Ana", colaborador.getNome());
        assertEquals("ana@empresa.com", colaborador.getEmail());
        assertEquals("Analista", colaborador.getCargo());
        assertNull(colaborador.getArea());
    }
}
