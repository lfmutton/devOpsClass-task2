// Modulo "usuario" do monolito modular.
// O pacote base (com.exemplo.usuario.usuario) e a API publica do modulo: hoje so a classe UsuarioApi.
// Tudo que fica em ".internal" e privado e nao deve ser importado por outros modulos.
// Dependencias permitidas: assinatura, mensalidade, colaborador (ColaboradorCriadoEvent) e shared.
package com.exemplo.usuario.usuario;
