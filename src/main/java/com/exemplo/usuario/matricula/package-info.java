// Modulo: MATRICULA.
// Liga um usuario a um curso e controla o ciclo de vida da matricula (status e nota).
// Depende de: usuario (UsuarioApi), curso (CursoService), assinatura (AssinaturaService) e shared.
// /api/matriculas/minhas usa o id do JWT: o id do colaborador e o mesmo do usuario (cadastro unico).
// Nenhum outro modulo depende de matricula, por isso este pacote base nao expoe API publica:
// todo o codigo fica em .internal (privado do modulo).
package com.exemplo.usuario.matricula;
