package com.exemplo.usuario.usuario.internal.service;

import com.exemplo.usuario.colaborador.ColaboradorCriadoEvent;
import com.exemplo.usuario.colaborador.ColaboradorEntrouEvent;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

// Cadastro unico: quando o colaborador cria a conta na home, nasce o perfil de aluno dele
// (assinatura, mensalidade e matriculas), com o MESMO id do colaborador.
// @EventListener roda de forma sincrona, na mesma transacao do cadastro do colaborador:
// se algo falhar aqui, a conta inteira e desfeita.
@Component
public class PerfilDoColaboradorListener {

    private final CadastroUsuarioService cadastro;

    public PerfilDoColaboradorListener(CadastroUsuarioService cadastro) {
        this.cadastro = cadastro;
    }

    @EventListener
    public void aoCriarColaborador(ColaboradorCriadoEvent evento) {
        cadastro.criarParaColaborador(evento.colaboradorId(), evento.nome(), evento.email());
    }

    // conta criada antes do cadastro unico: ganha o perfil no primeiro login (se ja tem, nada muda)
    @EventListener
    public void aoEntrar(ColaboradorEntrouEvent evento) {
        cadastro.criarParaColaborador(evento.colaboradorId(), evento.nome(), evento.email());
    }
}
