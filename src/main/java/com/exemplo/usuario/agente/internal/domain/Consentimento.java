package com.exemplo.usuario.agente.internal.domain;

import java.time.Instant;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// O colaborador autoriza o agente a usar algumas ferramentas por um tempo.
// Pode revogar quando quiser: o core confere isso a cada chamada, entao vale na hora.
@Entity
@Table(name = "consentimentos")
public class Consentimento {

    @Id
    private UUID id;

    @Column(name = "colaborador_id", nullable = false)
    private Long colaboradorId;

    // escopos separados por espaco (mesmo formato da claim "scope" do token)
    @Column(nullable = false, length = 500)
    private String escopos;

    @Column(name = "concedido_em", nullable = false)
    private Instant concedidoEm;

    @Column(name = "expira_em", nullable = false)
    private Instant expiraEm;

    @Column(name = "revogado_em")
    private Instant revogadoEm;

    protected Consentimento() {
    }

    public Consentimento(Long colaboradorId, Set<EscopoFerramenta> escopos, Instant agora, Instant expiraEm) {
        if (colaboradorId == null) {
            throw new IllegalArgumentException("colaboradorId e obrigatorio");
        }
        if (escopos == null || escopos.isEmpty()) {
            throw new IllegalArgumentException("informe ao menos um escopo");
        }
        if (!expiraEm.isAfter(agora)) {
            throw new IllegalArgumentException("a validade tem que ser no futuro");
        }
        this.id = UUID.randomUUID();
        this.colaboradorId = colaboradorId;
        this.escopos = escopos.stream().map(EscopoFerramenta::valor).sorted().collect(Collectors.joining(" "));
        this.concedidoEm = agora;
        this.expiraEm = expiraEm;
    }

    public void revogar(Instant agora) {
        if (revogadoEm == null) {
            this.revogadoEm = agora;
        }
    }

    // vazio = pode; senao, o motivo da recusa (vai pra auditoria)
    public Optional<String> recusa(Long colaborador, EscopoFerramenta escopo, Instant agora) {
        if (!colaboradorId.equals(colaborador)) {
            return Optional.of("consentimento de outro colaborador");
        }
        if (revogadoEm != null) {
            return Optional.of("consentimento revogado");
        }
        if (!agora.isBefore(expiraEm)) {
            return Optional.of("consentimento expirado");
        }
        if (!getEscopos().contains(escopo)) {
            return Optional.of("consentimento nao cobre " + escopo.valor());
        }
        return Optional.empty();
    }

    public boolean ativo(Instant agora) {
        return revogadoEm == null && agora.isBefore(expiraEm);
    }

    public Set<EscopoFerramenta> getEscopos() {
        return Arrays.stream(escopos.split(" "))
                .map(EscopoFerramenta::de)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    public UUID getId() {
        return id;
    }

    public Long getColaboradorId() {
        return colaboradorId;
    }

    public Instant getConcedidoEm() {
        return concedidoEm;
    }

    public Instant getExpiraEm() {
        return expiraEm;
    }

    public Instant getRevogadoEm() {
        return revogadoEm;
    }
}
