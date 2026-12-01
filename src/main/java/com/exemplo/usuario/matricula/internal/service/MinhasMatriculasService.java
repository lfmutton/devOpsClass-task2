package com.exemplo.usuario.matricula.internal.service;

import com.exemplo.usuario.matricula.internal.dto.MatriculaResponseDTO;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.util.List;

// Matriculas de quem esta logado (cadastro unico).
// O JWT da home traz o id do colaborador (sub), que e o MESMO id do usuario (cadastro unico).
// Assim o colaborador se matricula sem digitar o id de usuario.
@Service
public class MinhasMatriculasService {

    private final MatriculaService matriculas;

    public MinhasMatriculasService(MatriculaService matriculas) {
        this.matriculas = matriculas;
    }

    public MatriculaResponseDTO matricular(Jwt sessao, Long cursoId, boolean bonus) {
        return matriculas.matricular(usuarioLogado(sessao), cursoId, bonus);
    }

    public List<MatriculaResponseDTO> listar(Jwt sessao) {
        return matriculas.listarPorUsuario(usuarioLogado(sessao));
    }

    private Long usuarioLogado(Jwt sessao) {
        // sem JWT = entrou com o Basic do admin, que nao e um colaborador
        if (sessao == null) {
            throw new IllegalStateException("Disponivel so para colaborador logado pela home");
        }
        return Long.valueOf(sessao.getSubject());
    }
}
