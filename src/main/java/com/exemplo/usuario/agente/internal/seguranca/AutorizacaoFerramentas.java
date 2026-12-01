package com.exemplo.usuario.agente.internal.seguranca;

import java.time.Instant;
import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;

import com.exemplo.usuario.agente.internal.domain.EscopoFerramenta;
import com.exemplo.usuario.agente.internal.repository.ConsentimentoRepository;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

// Regra do RNF03, chamada no comeco de cada ferramenta:
// token com o escopo + token do mesmo colaborador + consentimento valido no banco.
// O consentimento e conferido sempre (nao so na hora de gerar o token): revogou, vale na hora.
// Toda decisao vai pra auditoria.
@Component
public class AutorizacaoFerramentas {

    private final ConsentimentoRepository consentimentos;
    private final AuditoriaAgente auditoria;

    public AutorizacaoFerramentas(ConsentimentoRepository consentimentos, AuditoriaAgente auditoria) {
        this.consentimentos = consentimentos;
        this.auditoria = auditoria;
    }

    public void exigir(Jwt token, Long colaboradorId, EscopoFerramenta escopo, String acao) {
        String consentimentoId = token.getClaimAsString("consentimento_id");
        Optional<String> recusa = recusa(token, colaboradorId, escopo, consentimentoId);

        auditoria.registrar(token.getSubject(), colaboradorId, consentimentoId, acao,
                recusa.isEmpty(), recusa.orElse(null));

        if (recusa.isPresent()) {
            throw new AcessoAgenteNegadoException(recusa.get());
        }
    }

    private Optional<String> recusa(Jwt token, Long colaboradorId, EscopoFerramenta escopo, String consentimentoId) {
        String escopos = token.getClaimAsString("scope");
        if (escopos == null || Arrays.stream(escopos.split(" ")).noneMatch(escopo.valor()::equals)) {
            return Optional.of("token sem o escopo " + escopo.valor());
        }
        Object colaboradorDoToken = token.getClaim("colaborador_id");
        if (!(colaboradorDoToken instanceof Number n) || n.longValue() != colaboradorId) {
            return Optional.of("token de outro colaborador");
        }
        UUID id;
        try {
            id = UUID.fromString(consentimentoId);
        } catch (RuntimeException e) {
            return Optional.of("token sem consentimento");
        }
        return consentimentos.findById(id)
                .map(c -> c.recusa(colaboradorId, escopo, Instant.now()))
                .orElse(Optional.of("consentimento nao encontrado"));
    }
}
